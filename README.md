# AnotherPlayer

An Android video streaming application built around a reusable Media3 playback component,
with first-class support for live streaming.

The player is designed as a component rather than a screen: playback construction, state
derivation, live handling and error recovery live in a module that has no dependency on
this application and no dependency on Compose.

> **In development.** Built in phases with defined exit criteria — see
> [docs/roadmap.md](docs/roadmap.md) for current status.

## Why this project exists

Most video player examples put an `ExoPlayer` inside a composable, observe half a dozen raw
player properties, and stop. That works until the device rotates, the stream falls behind
the live window, or a second screen needs the same player.

This project is about the parts that come after that: state ownership, lifecycle, live
playback, error recovery, and a boundary that lets the playback implementation change
without a rewrite.

## Features

**Video on demand**

- Adaptive HLS playback
- Play, pause, seek, seek by interval, replay
- Distinct loading, buffering and error states
- Track selection: quality, audio and subtitles
- Fullscreen and orientation handling

**Live**

- Live detection that distinguishes a live stream from one still broadcasting
- Live offset tracking and a stable at-live-edge indicator
- Jump to live
- Sliding live window rendered correctly in the progress bar
- Automatic behind-live-window recovery
- Bounded retry with backoff for network failures
- Rebuffering distinguished from initial buffering

## Architecture at a glance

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
                                       androidx.media3
```

Four rules hold the graph together:

1. Nothing depends on `:app`.
2. `:player` depends on no other module in this project.
3. No feature depends on another feature.
4. `androidx.media3.exoplayer.*` appears in exactly one module.

## State flow

```
ExoPlayer ──Player.Listener──▶ PlaybackController ──StateFlow<PlayerState>──▶ ViewModel
                                                                                  │
                                                              collectAsStateWithLifecycle
                                                                                  ▼
                                                                    Stateless composables
```

Playback state is derived from the player by a pure snapshot function, so there is no
second state machine to fall out of sync. Playback position is published on its own flow,
because folding a value that changes several times per second into the main state would
recompose every control on screen at that rate.

## Design highlights

**The abstraction boundary is drawn around behaviour, not around the `Player` type.**
`androidx.media3.common.Player` is already an interface with several implementations, so
duplicating it would substitute nothing. What is hidden is everything that decides how
playback behaves. The trade-off, including its weakness, is recorded in
[ADR 0002](docs/adr/0002-player-abstraction-boundary.md).

**The view model owns the player.** Rotation costs nothing, release is deterministic, and
there is no `android:configChanges` workaround and no process-wide singleton.
[ADR 0003](docs/adr/0003-player-lifecycle-ownership.md).

**Live is a mode, not a flag.** Detection uses two signals rather than one, the live edge
has a tolerance band so the indicator does not flicker against ExoPlayer's continuous speed
adjustment, and falling behind the live window is treated as recovery rather than failure.
[docs/live-streaming.md](docs/live-streaming.md).

**Tests avoid mocking the player.** Media3's `SimpleBasePlayer` provides a genuine `Player`
implementation to test state derivation against, and Robolectric runs a real ExoPlayer on
the JVM for behaviour that needs one. [docs/testing.md](docs/testing.md).

## Documentation

| Document | Contents |
| --- | --- |
| [architecture.md](docs/architecture.md) | Modules, dependency rules, state management, dependency injection, error handling |
| [player-architecture.md](docs/player-architecture.md) | The playback abstraction, state pipeline, lifecycle, threading |
| [live-streaming.md](docs/live-streaming.md) | Live detection, offset, recovery policy, error taxonomy |
| [testing.md](docs/testing.md) | What is tested, how, and what deliberately is not |
| [adr/](docs/adr/) | Decisions that had real alternatives |
| [roadmap.md](docs/roadmap.md) | Phases, scope and exit criteria |

## Building

Requires JDK 17 or newer and the Android SDK with API 37 installed. The Gradle wrapper
provisions its own toolchain.

```bash
./gradlew assembleDebug
```

## Testing

```bash
./gradlew test          # unit and Robolectric tests
./gradlew lint          # Android Lint
./gradlew spotlessCheck # formatting
```

Instrumented tests need a connected device or emulator:

```bash
./gradlew connectedDebugAndroidTest
```

## Tech stack

Kotlin · Jetpack Compose · Material 3 · Media3 ExoPlayer · Coroutines and Flow · Hilt ·
Navigation Compose · kotlinx.serialization · JUnit · Robolectric · Turbine

## Licence

Test streams referenced by this project are publicly available endpoints published for
testing purposes and are not redistributed here.
