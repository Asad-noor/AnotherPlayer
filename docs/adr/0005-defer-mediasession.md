# 0005 — MediaSession deferred

**Status:** Accepted. Re-evaluated with the player implemented; conclusion unchanged.

## Context

Media3 provides `MediaSession`, `MediaSessionService` and `MediaController`. Together they
enable background playback, notification and lock screen controls, hardware and Bluetooth
media keys, and integration with Android Auto and Wear.

They are also the standard answer to "how do I show I know Media3", which makes them
tempting to adopt regardless of requirement.

## Decision

Do not implement `MediaSession` or `MediaSessionService`. Background playback is out of
scope.

## Consequences

The player stays owned by its view model with a simple, deterministic lifecycle. No
foreground service, no service lifecycle to reason about, no notification channel, and no
media permissions.

The application does not support background audio, lock screen controls or media keys. For
a video streaming application whose content is watched rather than listened to, that is a
defensible product position rather than a gap.

Adding a service without a requirement would introduce lifecycle complexity, a permission
and a notification for capabilities the product does not offer — complexity that reads as
unfamiliarity with the cost, not familiarity with the API.

## Re-evaluation, with the player built

The original record claimed that adopting a session later would be a contained change. That
claim was worth testing rather than repeating, because a deferral is only responsible if the
thing being deferred stays affordable.

**What was verified.** `ExoPlaybackController` was changed to take Media3's `Player` rather
than `ExoPlayer`. It compiles unchanged and the full test suite passes, which establishes
that nothing in the controller requires the ExoPlayer type. Independently,
`androidx.media3.session.MediaController` is declared as
`implements androidx.media3.common.Player`.

Together those mean a session-backed player satisfies everything the controller asks of a
player. The abstraction boundary drawn in ADR 0002 holds: `PlaybackController`, the state
model, the state mapper, the recovery policy, the track selector and every screen are
unaffected by the swap.

**What would still change, and is not trivial.** The contained part is the part above. The
rest is real work, and pretending otherwise would make this record useless:

- A `MediaController` is obtained asynchronously, through a `ListenableFuture` against a
  `SessionToken`. `PlaybackControllerFactory.create()` is synchronous today, so either the
  factory becomes suspending or the controller gains a connecting state. That is a change to
  the public surface, not an internal one.
- Ownership moves. The player would outlive the view model, which is the entire point of
  background playback, so ADR 0003's "release in `onCleared`" no longer applies and the
  service becomes responsible for the player's lifetime.
- `release()` changes meaning: releasing a controller disconnects from a session, it does not
  release the player behind it.
- A foreground service brings a notification, a service lifecycle, and on recent Android
  versions a `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permission and service type.
- Available commands become negotiable. A session can withhold commands, so calls that are
  unconditionally valid against `ExoPlayer` may need to be guarded.

The honest summary is that the *state and presentation layers* are insulated, which is what
the architecture set out to achieve, while *construction and ownership* would be rewritten.

## Revisit if

Background or picture-in-picture playback becomes a requirement, or the application needs to
appear in system media controls, on Wear, or in Android Auto. Picture-in-picture is the most
likely trigger, since it is a video feature rather than an audio one.
