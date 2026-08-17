# Architecture

## Overview

AnotherPlayer is a multi-module Android application built around a reusable media playback
component. The application layer describes *what* should play; the playback module decides
*how* it plays.

The architecture is organised around one idea:

> The player is a component, not a screen.

Everything else — module boundaries, state ownership, the dependency rules — follows from
keeping that true.

## Principles

**Dependency direction is enforced, not documented.** Rules that live only in a README are
rules that erode. The module graph makes the important ones impossible to violate: the
playback module cannot reach into the application because it does not depend on it.

**Abstractions must earn their place.** Every interface in this codebase exists because
something else needs to substitute for it — a test fake, a future implementation, or a
module boundary. An interface with exactly one implementation and no substitution scenario
is deleted.

**State has one owner.** Playback state is derived from the player and nowhere else. There
is no second copy in a view model waiting to drift out of sync.

**Small deliberate surface.** Public API is the part that is expensive to change, so it is
kept small. Kotlin's `internal` visibility does most of the work.

## Module graph

```
                            ┌─────────┐
                            │  :app   │
                            └────┬────┘
                 ┌───────────────┼────────────────┐
                 ▼               ▼                ▼
        ┌────────────────┐  ┌───────────────┐  ┌────────────────────┐
        │:feature:catalog│  │:feature:player│  │ :core:designsystem │
        └───────┬────────┘  └───┬───────┬───┘  └──────────▲─────────┘
                │               │       │                 │
                ▼               ▼       ▼                 │
          ┌───────────┐   ┌─────────────┐  ┌────────────┐ │
          │:core:data │◀──┘             │  │:player:ui  │─┘
          └─────┬─────┘                 │  └──────┬─────┘
                ▼                       │         │
          ┌────────────┐                ▼         ▼
          │:core:model │            ┌──────────────────┐
          └────────────┘            │     :player      │
                                    └────────┬─────────┘
                                             ▼
                                  androidx.media3 (exoplayer,
                                    exoplayer-hls, common)
```

## Module catalogue

| Module | Responsibility | Notably does *not* contain |
| --- | --- | --- |
| `:app` | Application class, single activity, navigation host, dependency injection root, theme wiring | Business logic, playback logic |
| `:player` | Playback: player construction and configuration, state derivation, commands, live handling, error mapping | Compose, application models, networking |
| `:player:ui` | Stateless Compose player component and its controls | Player construction, view models, navigation |
| `:core:model` | Immutable domain types shared by the application layer | Behaviour, framework types |
| `:core:data` | `MediaCatalogRepository` and its sources | UI, playback |
| `:core:designsystem` | Theme, colour and type tokens, shared components | Feature-specific composables |
| `:core:testing` | Fixtures, fakes and rules used by other modules' tests | Anything shipped in the APK |
| `:feature:catalog` | Browse screen and its view model | Playback |
| `:feature:player` | Player *screen*: view model, navigation arguments, fullscreen and orientation, catalog lookup | Reusable player UI, ExoPlayer |

## Dependency rules

Four invariants. Each one is checkable, and each one exists to prevent a specific failure.

**1. Nothing depends on `:app`.**
`:app` is the composition root. Anything it owns that another module needs is in the wrong
place.

**2. `:player` is a leaf. It depends on no other module in this project.**
This is the rule that makes the playback module genuinely reusable rather than nominally
reusable. It is why `:player` defines its own `PlayerMediaItem` instead of accepting
`:core:model`'s `Media`.

**3. No feature depends on another feature.**
Features communicate through navigation and through `:core:data`. A feature-to-feature edge
is the first step toward a graph that cannot be reasoned about.

**4. `androidx.media3.exoplayer.*` appears in exactly one module: `:player`.**
Features may reference `androidx.media3.common.Player`, and only to attach a rendering
surface. See [player-architecture.md](player-architecture.md) for why that exception exists
and why it is narrow.

## Modules deliberately not created

Recording what was rejected is as useful as recording what was chosen.

**`:core:common`** — a module named for what it is not. Modules named "common" accumulate
whatever has no obvious home, and once they have twenty unrelated classes nothing can be
extracted from them. If something is shared, it is shared for a reason, and that reason is
a better module name.

**`:core:network`** — there is no backend. Introducing Retrofit to parse a file bundled in
the APK would be infrastructure pretending to be architecture. The repository interface
exists from the start, so a remote source is an addition rather than a rewrite; that
addition happens in Phase 6.

**`:core:logging`** — it would be about thirty lines. The playback module defines and
consumes its own logging interface, because that is where log volume and diagnostic value
actually are. A shared module gets extracted when there is a third consumer, not before.

**`:player:api` and `:player:implementation` as separate Gradle modules** — Kotlin's
`internal` visibility already prevents other modules from reaching the implementation.
Splitting into two modules to enforce the same thing triples the build configuration and
buys nothing. If the boundary later needs machine enforcement, a test asserting the public
API surface is cheaper than a module.

## Layering

The conceptual layering is presentation over domain over data, applied where it helps and
skipped where it does not.

There are no use case classes for operations that forward a single call. A
`PausePlaybackUseCase` that calls `controller.pause()` adds a file, a constructor
parameter, a test and an indirection, and removes nothing. Playback commands live on the
playback abstraction, which is where the behaviour is.

Use cases appear only when logic spans more than one source and does not belong to any of
them.

## State management

State flows in one direction, and each stage narrows it.

```
ExoPlayer  ──Player.Listener──▶  PlaybackController
                                       │  StateFlow<PlayerState>
                                       │  StateFlow<PlaybackPosition>
                                       ▼
                                 PlayerViewModel  ──▶  PlayerUiState
                                       │
                            collectAsStateWithLifecycle()
                                       ▼
                             Stateless composables
```

Mutable state is never exposed. `MutableStateFlow` instances are private to their owner and
published as `StateFlow`. View models expose immutable UI state and accept events; they do
not hand out setters.

Playback position is published separately from player state. This is a deliberate
performance decision and is explained in
[player-architecture.md](player-architecture.md#why-position-is-a-separate-flow).

## Dependency injection

Hilt, with construction pushed to the edges.

The playback module exposes a factory rather than a pre-built player. A player is a heavy,
stateful, thread-affine resource with a lifecycle that must be tied to a specific screen, so
it cannot be a singleton and it cannot be built in a composable. The factory lets the view
model own exactly one, for exactly as long as it needs it.

Process-scoped singletons are limited to genuinely process-scoped resources — shared HTTP
and data source factories. Each one carries a comment explaining why it is a singleton.

There is no service locator, no `object` holding mutable state, and no globally reachable
player instance.

## Error handling

Playback failures are mapped at the boundary. `PlaybackException` does not travel beyond
`:player`; it is translated into a sealed application error type that the UI can act on.

Every error carries diagnostic detail for logs and a category for behaviour. The category
decides whether the failure is retried automatically, retried on user request, or terminal.
Nothing is caught and discarded.

The full taxonomy and the recovery policy are in
[live-streaming.md](live-streaming.md#error-taxonomy-and-recovery).

## Logging

The playback module defines a small logging interface and depends on it, rather than calling
`android.util.Log` directly. Playback is the part of the system whose behaviour is hardest
to reconstruct after the fact — buffering, bitrate switches, recovery attempts — so its
diagnostics are worth being able to route, silence or capture in tests.

Log output never includes media URLs with credentials or user-identifying values. Verbose
playback logging is compiled for debug builds only.

Nothing in this codebase uses `println`.

## Build architecture

A `build-logic` included build provides convention plugins. With nine modules, the choice is
between one plugin and nine copies of the same configuration; the copies drift.

Dependency versions live in `gradle/libs.versions.toml`. Versions are verified against
Google Maven and Maven Central rather than copied from articles, because Media3, AGP and KSP
each have compatibility constraints that secondary sources report inaccurately.

One toolchain constraint shapes the build: AGP 9 supplies Kotlin itself. This makes `kapt`
unavailable, so KSP is the only annotation processor, and KSP's version must track AGP's
built-in Kotlin version exactly.

## Extension points

The architecture anticipates these without implementing them:

- **Additional streaming formats.** Format resolution is confined to one factory in
  `:player`. DASH is a dependency and a branch.
- **Background playback.** The playback module depends on Media3's `Player`, which
  `MediaController` also implements, so the state and presentation layers are insulated from
  a session-backed player. Construction and ownership are not. See ADR 0005.
- **A remote catalog.** `MediaCatalogRepository` already abstracts its source.
- **Other surfaces.** `:player` has no Compose dependency, so TV, Auto or a widget can reuse
  it without inheriting the phone UI.
