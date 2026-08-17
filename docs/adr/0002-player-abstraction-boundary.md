# 0002 — Where the playback abstraction boundary sits

**Status:** Accepted

## Context

The application should not depend on ExoPlayer directly, so that the playback implementation
can change without a rewrite. The obvious reading of that requirement is to define an
interface that hides Media3 entirely.

Two facts complicate it.

First, `androidx.media3.common.Player` is already an interface with several implementations:
`ExoPlayer`, `MediaController`, `SimpleBasePlayer` and `CastPlayer`. It is itself an
abstraction over playback engines.

Second, `media3-ui-compose`'s `PlayerSurface` requires a real `Player`. Hiding the player
completely would mean reimplementing surface attachment, video sizing and shutter handling.

## Decision

Draw the boundary around playback *behaviour*, not around the `Player` type.

`PlaybackController` is the public interface. It owns player construction and
configuration, state derivation, commands, media source resolution, error mapping and the
live recovery policy. It exposes `val mediaPlayer: Player` for one purpose: attaching a
rendering surface.

`androidx.media3.exoplayer.*` remains confined to `:player`.

## Consequences

The stated goal is met: no screen depends on ExoPlayer, and the implementation can be
replaced — including by a `MediaController` backed by a service — without changing the
interface or the UI, because both implement `Player`.

The cost is honest. `Player` is reachable from the UI layer, so the encapsulation is by
documented convention rather than by the compiler. Commands issued through it would bypass
state derivation and the recovery policy. This is a real weakness of the design, mitigated
by keeping the exposure narrow and documenting the reason not to use it.

A duplicated wrapper interface was rejected. It would substitute nothing, would need
widening whenever a screen required a capability Media3 already provided, and is the kind
of abstraction that exists to satisfy a rule rather than a need.

## Revisit if

`media3-ui-compose` gains a way to attach a surface without a `Player` reference, or the UI
layer is found to be issuing commands through `mediaPlayer`.
