# Live streaming

Live playback is not video on demand with a badge. The seek bar means something different,
the end of the buffer moves, positions expire, and the failure modes are ones video on
demand never encounters. This document describes how the playback module treats live as a
distinct mode.

## Detecting live

Two Media3 signals are needed, and using only the first is a common mistake.

| Signal | Question it answers |
| --- | --- |
| `Player.isCurrentMediaItemLive` | Is this a live stream? |
| `Player.isCurrentMediaItemDynamic` | Is the window still growing? |

A live stream that has finished broadcasting stays `isCurrentMediaItemLive == true` while
its recorded window remains seekable. If the live indicator were driven by that flag alone,
it would keep claiming the stream is live after the broadcast ended, and the jump-to-live
control would keep offering to seek to an edge that no longer advances.

So the module derives:

- **live content** from `isCurrentMediaItemLive`, and
- **currently broadcasting** from `isCurrentMediaItemDynamic`.

The live indicator and the jump-to-live control require both.

## Live state

```kotlin
data class LiveState(
    val isAtLiveEdge: Boolean,
    val liveOffsetMs: Long,
    val targetOffsetMs: Long,
    val windowDurationMs: Long,
    val canSeekToLiveEdge: Boolean,
)
```

Sources:

| Field | Derived from |
| --- | --- |
| `liveOffsetMs` | `Player.getCurrentLiveOffset()` |
| `targetOffsetMs` | `Timeline.Window.liveConfiguration.targetOffsetMs` |
| `windowDurationMs` | `Timeline.Window.durationUs` |
| `isAtLiveEdge` | `liveOffsetMs` compared against `targetOffsetMs`, within a tolerance |
| `canSeekToLiveEdge` | The window is dynamic and seeking is permitted |

`LiveState` is computed as a pure function of a `Timeline.Window` and the current live
offset, which is what makes it testable without a player. See [testing.md](testing.md).

### Why the live edge needs a tolerance

ExoPlayer continuously adjusts playback speed near the live edge to converge on the target
offset, through `DefaultLivePlaybackSpeedControl`. The measured live offset therefore
oscillates around the target rather than settling on it.

Comparing the offset to the target for equality — or testing whether it is below the target
— makes `isAtLiveEdge` flip several times per second. The visible result is a live
indicator that flickers and a jump-to-live button that appears and disappears while the
viewer is already watching live.

The module treats the viewer as being at the live edge while the offset is within a
tolerance band around the target. The tolerance is a single named constant in one place,
not a threshold repeated at each call site.

## Jumping to live

`seekToDefaultPosition()`, not `seekTo(duration)`.

The default position is the point Media3 considers the intended live start, accounting for
the target offset and the stream's own configuration. Seeking to the duration means seeking
to the very edge of the buffer, which starts playback with no safety margin and causes an
immediate rebuffer.

## The live window

A live window slides. Both ends move: new media is appended at the live edge, and older
media falls out of the window and stops being seekable.

`onTimelineChanged` recomputes `LiveState`. The progress bar renders the current window
rather than a fixed zero-to-duration range, so:

- the seekable region reflects what is actually still available,
- the playhead's distance from the live edge is meaningful, and
- a position that has expired out of the window is not offered as a seek target.

## Error taxonomy and recovery

`PlaybackException` never leaves the playback module. It is mapped to an application error
with a category that determines behaviour.

```kotlin
sealed interface PlayerError {
    val diagnostics: ErrorDiagnostics

    data class Network(...) : PlayerError
    data class StreamUnavailable(...) : PlayerError
    data class UnsupportedMedia(...) : PlayerError
    data class Decoder(...) : PlayerError
    data class Authentication(...) : PlayerError
    data class Timeout(...) : PlayerError
    data class BehindLiveWindow(...) : PlayerError
    data class Unknown(...) : PlayerError
}
```

`ErrorDiagnostics` carries the Media3 error code name and the underlying cause. It is for
logs, never for display. Users see a cause and an action; they do not see a stack trace.

### Recovery policy

| Condition | Behaviour |
| --- | --- |
| `ERROR_CODE_BEHIND_LIVE_WINDOW` | Seek to the default position and re-prepare, automatically |
| Recoverable network failure | Retry with bounded exponential backoff, then surface with a retry action |
| Timeout | Treated as a network failure |
| Unsupported media, decoder failure, authentication failure | Surface immediately; retrying cannot succeed |
| Unknown | Surface with a retry action |

### Behind the live window

The most common live failure. A viewer pauses, or a long rebuffer occurs, and the playback
position falls out of the window that is still available.

This is not an error condition from the viewer's perspective — the stream is fine and they
are still watching it. Presenting a failure dialog would be wrong. The module handles it by
seeking to the default position and re-preparing, and reports a recovering state rather
than an error. The viewer sees a brief buffer and rejoins at the live edge.

Recovery is bounded. Repeated behind-live-window failures in quick succession indicate a
device that cannot keep up rather than a transient stall, and are surfaced after the limit
is reached instead of retried forever.

### Network failures

Retries use bounded exponential backoff. The attempt count is part of the state, so the UI
can say that it is reconnecting rather than appearing frozen — a spinner with no
explanation is indistinguishable from a hang.

When attempts are exhausted the error is surfaced with a retry action. Nothing is caught
and discarded, and every recovery attempt is logged with its cause.

## Buffering

Initial buffering and rebuffering are the same Media3 state but different situations, and
they call for different presentation.

| | Detected by | Presentation |
| --- | --- | --- |
| Initial buffering | Buffering with no frame rendered yet | Full loading indicator |
| Rebuffering | Buffering after playback has started | Subtle indicator over the retained last frame |

Replacing a paused video frame with a blank loading screen on every brief stall is more
disruptive than the stall.

## Adaptive bitrate

Media3's adaptive track selection is used as designed. Live streams are exactly where
adaptation matters, because a viewer who cannot sustain the highest rendition must degrade
rather than fall behind the window.

Explicit quality selection arrives in Phase 6, alongside an automatic option that returns
control to the adaptive selector. Pinning a rendition is the user's choice to make and
their bandwidth to bear.

## Test streams

Public test streams are used for development. They are referenced from one place so that a
dead endpoint is a single edit, and a failing stream degrades to the module's ordinary error
handling rather than a broken screen. No credentials are committed, and no private
endpoints are referenced.
