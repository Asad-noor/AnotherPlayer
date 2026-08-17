# Player architecture

The playback module is the centre of this project. Everything in this document exists to
support one goal: playback is a component that a screen uses, not a behaviour that a screen
implements.

## Layers

```
   :player:ui              stateless composables — state in, events out
        ▲  PlayerState          │  commands
        │                       ▼
   :feature:player         PlayerViewModel — owns one controller for its lifetime
        ▲  StateFlow<PlayerState>
        │
   :player  (public)       PlaybackController
        ▲
   :player  (internal)     ExoPlaybackController, state mapping, error mapping,
        ▲                  media source resolution, live handling
        │
   androidx.media3         ExoPlayer, HlsMediaSource, DefaultLivePlaybackSpeedControl
```

## The abstraction boundary

This is the decision most worth scrutinising, so it is stated plainly.

Media3's `androidx.media3.common.Player` is already an interface with several
implementations: `ExoPlayer`, `MediaController`, `SimpleBasePlayer`, `CastPlayer`. Wrapping
it in a hand-written interface that mirrors it method for method would add a layer that
substitutes nothing, and would have to be widened every time a screen needed a capability
Media3 already exposed.

So the boundary is not drawn around `Player`. It is drawn around **everything that decides
how playback behaves**:

| Hidden inside `:player` | Why it is hidden |
| --- | --- |
| `ExoPlayer` construction and configuration | Buffering policy, renderers and track selection are playback decisions, not screen decisions |
| Media source resolution | Keeps format and MIME logic in one place |
| `Player.Listener` plumbing | Callback-shaped APIs should not leak into view models |
| Error mapping | `PlaybackException` is a diagnostic type, not a UI type |
| Live offset handling and recovery policy | Behaviour that must be identical on every screen |
| Buffering and load control tuning | Performance decisions belong with the player |

`PlaybackController` is the public surface:

```kotlin
interface PlaybackController {

    val state: StateFlow<PlayerState>
    val position: StateFlow<PlaybackPosition>

    /**
     * The underlying Media3 player, exposed solely so that Compose can attach a rendering
     * surface to it. Commands must go through this interface instead, so that state
     * derivation and the live recovery policy stay authoritative.
     */
    val mediaPlayer: Player

    /** A one-shot read, for saving position when nothing is collecting [position]. */
    fun currentPosition(): PlaybackPosition

    fun setMedia(item: PlayerMediaItem, startPositionMs: Long = UNSET_START_POSITION, playWhenReady: Boolean = false)
    fun play()
    fun pause()
    fun stop()

    fun seekTo(positionMs: Long)
    fun seekForward()
    fun seekBack()
    fun replay()
    fun seekToLiveEdge()

    fun setPlaybackSpeed(speed: Float)

    fun selectVideoTrack(choice: TrackChoice)
    fun selectAudioTrack(choice: TrackChoice)
    fun selectTextTrack(choice: TrackChoice)

    fun retry()
    fun release()
}
```

### On exposing `mediaPlayer`

`media3-ui-compose`'s `PlayerSurface` takes a real `Player`. Hiding the player completely
would mean reimplementing surface attachment, video sizing and shutter handling — code that
is subtle, easy to get wrong, and already maintained by the library.

So the exception is granted, and then made as narrow as possible:

- it exists for surface attachment only, which is stated in its documentation;
- issuing commands through it bypasses state derivation and the recovery policy, which is
  the concrete reason not to;
- `androidx.media3.exoplayer.*` is still confined to `:player`, so no screen can reach
  ExoPlayer-specific behaviour;
- swapping the implementation, including to a `MediaController` backed by a service, does
  not change this signature, because both are `Player`.

This is a real trade-off rather than a free one. The alternative — a fully opaque
abstraction — buys stricter encapsulation and costs a reimplementation of surface handling
that would be worse than the library's. See ADR 0002.

Track selection takes a `TrackChoice` rather than a track, because "automatic" is not one
more entry in a list: Media3 expresses a pinned track as an override and adaptive selection
as the absence of one, so choosing automatic means removing something. It also means the
chosen track and the playing track are different questions — a quality menu shows "Auto" as
chosen and "720p" as current.

### Why there is no command type

A sealed `PlayerCommand` hierarchy is worth building when commands must cross a process
boundary, be queued, replayed, or uniformly logged. None of those apply here. A command
type would add a class, a dispatch `when`, and an indirection between the call site and the
behaviour, in exchange for nothing. Direct methods are easier to read and easier to fake in
tests.

If background playback introduces a service boundary, this is worth revisiting.

## State model

State is immutable and shaped so that invalid combinations are hard to express.

```kotlin
data class PlayerState(
    val playback: PlaybackState,
    val isPlaying: Boolean,
    val mediaItem: PlayerMediaItem?,
    val timeline: PlaybackTimeline,
    val live: LiveState?,
    val tracks: TrackSelectionState,
    /** Set only when a failure is surfaced. Null while [recovery] is in progress. */
    val error: PlayerError?,
    /** Set while an automatic recovery is in flight, in which case [error] is null. */
    val recovery: RecoveryState?,
    val playbackSpeed: Float,
    val videoDimensions: VideoDimensions,
)

sealed interface PlaybackState {
    data object Idle : PlaybackState
    /** Carries whether anything has been shown yet: a first load and a stall need different presentation. */
    data class Buffering(val isInitial: Boolean) : PlaybackState
    data object Ready : PlaybackState
    data object Ended : PlaybackState
}
```

`live` is nullable rather than a boolean paired with a set of offset fields. When playback
is video on demand there is no live state at all, so there are no sentinel values to
misread and no way to render a live offset for content that has none. The UI reads
`state.live?.let { … }`, and the compiler enforces the check.

## State pipeline

```
ExoPlayer
   │  Player.Listener callbacks, on the player's application thread
   ▼
callbackFlow  ──▶  Player.toPlayerState()  ──▶  MutableStateFlow  (private)
                        pure snapshot                   │
                                                        ▼
                                            StateFlow<PlayerState>  (public)
```

### Snapshot mapping rather than incremental reduction

On each relevant listener callback, the full `PlayerState` is recomputed by reading the
player. It is not accumulated by applying deltas.

Media3 already guarantees the player is internally consistent. Maintaining a parallel
accumulator means maintaining a second state machine that can disagree with the first, and
disagreements of that kind surface as bugs that reproduce only after a specific sequence of
events.

The mapping is a pure function from a `Player` to a `PlayerState`, which also makes it
directly testable — see [testing.md](testing.md).

### Why position is a separate flow

Playback position changes continuously. Folding it into `PlayerState` would emit a new
state several times per second, and every composable reading player state would recompose
at that rate — for a value that only the scrubber and the timestamps care about.

`position` is therefore its own `StateFlow<PlaybackPosition>`, and the ticker that drives
it:

- runs only while playback is active, and
- stops when the controls are hidden, since nothing is displaying it.

This is the single largest recomposition cost in a video player UI, and it is cheaper to
design around than to profile later.

### One source of truth

The `MutableStateFlow` instances are private to the controller. The view model does not
copy playback state into its own fields; it holds only screen state — whether controls are
visible, whether the UI is fullscreen, which selection dialog is open — and combines that
with the controller's state when producing UI state.

## Lifecycle

The player is owned by the player screen's `ViewModel`, created through an injected
factory, and released in `onCleared()`.

| Event | Behaviour | Reasoning |
| --- | --- | --- |
| Rotation, configuration change | Nothing happens to the player | The view model survives, so playback continues and the buffer is retained |
| Enter fullscreen | UI state change within the same screen | Fullscreen is a layout concern; recreating the player would rebuffer |
| Backgrounded (`onStop`) | Pause, do not release | Retains the buffer for instant resume; revisited in Phase 9 |
| Navigated away | `onCleared()` releases | Deterministic, tied to a lifecycle that already exists |
| Process death | Media identifier and position restored from `SavedStateHandle` | Resume rather than restart |
| Two player screens | Two view models, two controllers | The factory makes independence the default |

### What is deliberately avoided

**No `android:configChanges` on the activity.** Suppressing configuration changes is a
workaround for state that does not survive recreation. Correct ownership removes the
problem, and suppressing the change would also mean handling resource updates by hand.

**No singleton player.** A process-scoped player cannot express "this screen is done with
it", which is how players leak decoders and keep buffering after the user has left.

**No player construction in a composable.** Composition can run at any time, more than
once, and off the back of unrelated state changes. Building a heavyweight, thread-affine
resource there is unsound regardless of how much `remember` is applied to it.

**No release from a `DisposableEffect` in the player UI.** The composable did not create
the player and does not know whether another surface still needs it. Releasing a resource
that something else owns is how playback dies on rotation.

### Threading

Media3 requires that a player is accessed from the thread it was built on. The controller
owns that constraint: it is constructed on the main thread and all command methods are
main-thread only. This is a documented precondition of the interface rather than something
each caller rediscovers.

## Media resolution

`PlayerMediaItem` describes what to play in the playback module's own vocabulary:

```kotlin
data class PlayerMediaItem(
    val id: String,
    val uri: String,
    val streamKind: StreamKind,
    val title: String?,
    val artworkUri: String?,
    val liveConfiguration: LiveConfiguration?,
)

sealed interface StreamKind {
    data object Hls : StreamKind
    data object Dash : StreamKind
    data object Progressive : StreamKind
    data object Inferred : StreamKind
}
```

The module does not accept the application's `Media` type. That is what keeps it liftable
into another codebase, and it forces the mapping to happen once, in `:feature:player`,
rather than implicitly everywhere.

Format resolution lives in a single internal factory. `StreamKind` is authoritative when
given; `Inferred` falls back to inspecting the URI. No MIME type string appears in a
composable, a view model, or a repository. Adding DASH is a dependency and one branch.

## Extension points

- **Background playback.** The controller binds to `Player`, not to `ExoPlayer`, and
  `MediaController` implements `Player`. So the state model, the mapper, the recovery policy
  and every screen are insulated from the swap — verified, not assumed. Construction and
  ownership would still be rewritten, because a `MediaController` is obtained asynchronously
  and outlives the view model. ADR 0005 records both halves.
- **Additional formats.** One factory, one branch.
- **Analytics.** Media3's `AnalyticsListener` attaches inside the controller, where the
  player already lives.
- **Other surfaces.** `:player` has no Compose dependency, so TV or Auto can reuse it.
