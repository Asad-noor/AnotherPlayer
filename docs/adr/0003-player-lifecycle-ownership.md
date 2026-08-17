# 0003 — The view model owns the player

**Status:** Accepted

## Context

A player is expensive to create, holds a scarce hardware decoder, and must be released
deterministically. Its lifetime has to survive configuration changes but end when the user
leaves the screen. Candidate owners are a process singleton, the composable, the activity,
or the screen's view model.

## Decision

The player screen's `ViewModel` owns one `PlaybackController`, obtained from an injected
factory and released in `onCleared()`.

While backgrounded, playback is paused but the player is not released.

## Consequences

Configuration changes cost nothing: the view model survives, so playback continues and the
buffer is retained. No `android:configChanges` declaration is needed, which means resource
updates continue to work normally.

Release is deterministic and tied to a lifecycle that already exists, so there is no
bespoke ownership protocol to get wrong.

Multiple player screens are independent by default, because each view model gets its own
controller.

The unfavourable consequence is decoder pressure. Retaining a player while backgrounded
holds a hardware video decoder, and low-end devices have very few. Devices under decoder
pressure may fail to start playback in another application. The alternative — releasing on
`onStop` — frees the decoder but discards the buffer and makes returning to the app cost a
full rebuffer. With `minSdk 24`, multi-window also means `onStop` does not reliably indicate
that the app is invisible.

Retention was chosen for now because the resume experience is the common case and the
decoder cost is theoretical until measured.

A process singleton was rejected outright: it cannot express that a screen is finished with
the player, which is how players leak decoders and continue buffering after the user has
navigated away.

## Revisit if

Phase 9 profiling shows decoder pressure in practice, or background playback is adopted, in
which case ownership moves to a service and this record is superseded.
