# 0005 — MediaSession deferred

**Status:** Accepted

## Context

Media3 provides `MediaSession`, `MediaSessionService` and `MediaController`. Together they
enable background playback, notification and lock screen controls, hardware and Bluetooth
media keys, and integration with Android Auto and Wear.

They are also the standard answer to "how do I show I know Media3", which makes it tempting
to adopt them regardless of requirement.

## Decision

Do not implement `MediaSession` or `MediaSessionService`. Background playback is out of
scope.

## Consequences

The player stays owned by its view model with a simple, deterministic lifecycle. No
foreground service, no service lifecycle to reason about, no notification channel, and no
media permissions.

The application does not support background audio, lock screen controls or media keys.
For a video streaming application whose content is watched rather than listened to, that is
a defensible product position rather than a gap.

Adopting a session later is a contained change rather than a rewrite, because
`MediaController` implements the same `androidx.media3.common.Player` interface that
`ExoPlayer` does. The affected surface is the controller implementation and its factory;
`PlaybackController`, the state model and the UI are unchanged. This property is the reason
the boundary in ADR 0002 was drawn where it was.

Adding a service without a requirement would introduce lifecycle complexity, a permission
and a notification for capabilities the product does not offer — complexity that reads as
unfamiliarity with the cost, not familiarity with the API.

## Revisit if

Background or picture-in-picture playback becomes a requirement, or the application needs
to appear in system media controls, on Wear, or in Android Auto.
