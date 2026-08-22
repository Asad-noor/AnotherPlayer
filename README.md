# AnotherPlayer

An Android video streaming application built around a reusable Media3 playback component,
with first-class support for live streaming.

The player is designed as a component rather than a screen: playback construction, state
derivation, live handling and error recovery live in a module that depends on nothing else
in this project and does not depend on Compose.

> **In development.** Built in phases with defined exit criteria. Phases 0–7 are complete —
> the application plays on-demand and live streams end to end. Test hardening, a performance
> pass and final polish remain. See [docs/roadmap.md](docs/roadmap.md).

| | | | |
|---|---|---|---|
| ![Catalogue](docs/images/home.png) | ![Player](docs/images/player.png) | ![Fullscreen](docs/images/fullscreen.png) | ![Quality selection](docs/images/quality.png) |
| Catalogue | Player | Fullscreen | Quality selection |

## Why this project exists

Most video player examples put an `ExoPlayer` inside a composable, observe half a dozen raw
player properties, and stop. That works until the device rotates, the stream falls behind
the live window, or a second screen needs the same player.

This project is about the parts that come after that: state ownership, lifecycle, live
playback, error recovery, and a boundary that lets the playback implementation change
without a rewrite.

## Features

**Playback**

- HLS, DASH and progressive delivery, chosen from catalogue metadata rather than guessed
  from the URL
- Adaptive bitrate, with quality, audio and subtitle selection — including an automatic
  option that hands the decision back to the adaptive selector
- Play, pause, seek, seek by interval, replay, playback speed
- Distinct loading, buffering, recovering and error states
- Fullscreen that is a state change rather than a destination, so the stream never reloads
- Playback survives rotation without a `configChanges` declaration

**Live**

- Live detection using two signals, so a finished broadcast stops claiming to be live
- Live offset tracking with a tolerance band, so the indicator does not flicker against
  ExoPlayer's continuous speed adjustment
- Jump to live, seeking to the stream's default position rather than the end of the buffer
- The sliding window rendered as a window rather than as a fixed duration
- Automatic behind-live-window recovery, presented as recovery rather than as failure
- Bounded retry with exponential backoff for network failures
- Rebuffering distinguished from initial buffering, so a stall keeps the last frame

## What it plays

A curated catalogue ships with the application: two continuously broadcasting news channels
and six Creative Commons short films, spanning HLS, DASH and progressive delivery so the
player is exercised across all three. Every endpoint was fetched and checked, and the live
channel was confirmed live by watching its media sequence advance. See
[Content and licensing](#content-and-licensing).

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
Player ──Player.Listener──▶ PlaybackController ──StateFlow<PlayerState>──▶ ViewModel
                                                                               │
                                                           collectAsStateWithLifecycle
                                                                               ▼
                                                                 Stateless composables
```

Playback state is derived from the player by a pure snapshot function, so there is no second
state machine to fall out of sync. Playback position is published on its own flow, produced
only while something collects it — folding a value that changes several times a second into
the main state would invalidate every control on screen at that rate.

## Design highlights

**The abstraction boundary is drawn around behaviour, not around the `Player` type.**
`androidx.media3.common.Player` is already an interface with several implementations, so
duplicating it would substitute nothing. What is hidden is everything that decides how
playback behaves. The trade-off, including its weakness, is recorded in
[ADR 0002](docs/adr/0002-player-abstraction-boundary.md).

**The claim that the boundary holds was tested, not asserted.** The controller binds to
`Player` rather than `ExoPlayer` — it compiles that way and the suite stays green — and
`MediaController` implements the same interface. So a session-backed player would leave the
state model and every screen untouched. What would *not* be contained is recorded in the
same place: [ADR 0005](docs/adr/0005-defer-mediasession.md).

**The view model owns the player.** Rotation costs nothing, release is deterministic, and
there is no `android:configChanges` workaround and no process-wide singleton.
[ADR 0003](docs/adr/0003-player-lifecycle-ownership.md).

**Live is a mode, not a flag.** Detection uses two signals rather than one, the live edge
has a tolerance band, and falling behind the window is treated as recovery rather than
failure. [docs/live-streaming.md](docs/live-streaming.md).

**"Automatic" is not one more entry in a list.** Media3 expresses a pinned track as an
override and adaptive selection as the absence of one, so the chosen track and the playing
track are different questions. Modelling them separately is what lets the quality menu read
"Auto — 720p".

**Tests avoid mocking the player.** Media3's `SimpleBasePlayer` provides a genuine `Player`
to test state derivation against, and Robolectric runs a real ExoPlayer on the JVM for
behaviour that needs one. [docs/testing.md](docs/testing.md).

## Documentation

| Document | Contents |
| --- | --- |
| [architecture.md](docs/architecture.md) | Modules, dependency rules, state management, dependency injection, error handling |
| [player-architecture.md](docs/player-architecture.md) | The playback abstraction, state pipeline, lifecycle, threading |
| [live-streaming.md](docs/live-streaming.md) | Live detection, offset, recovery policy, error taxonomy |
| [testing.md](docs/testing.md) | What is tested, how, and what deliberately is not |
| [adr/](docs/adr/) | Decisions that had real alternatives, including the unfavourable consequences |
| [roadmap.md](docs/roadmap.md) | Phases, scope and exit criteria |

## Building

Requires JDK 17 or newer and the Android SDK with API 37 installed. The Gradle wrapper
provisions its own toolchain.

```bash
./gradlew assembleDebug
```

The Kotlin version is supplied by the Android Gradle Plugin's built-in Kotlin support rather
than chosen here, which constrains KSP and some libraries to versions built against it. The
reasoning, and the one build flag it makes necessary, are in
[ADR 0007](docs/adr/0007-agp9-builtin-kotlin-ksp.md).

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
Navigation Compose · kotlinx.serialization · Coil · OkHttp · JUnit · Robolectric · Turbine

Convention plugins in an included build keep module configuration declarative, and
dependency versions live in a single version catalogue.

## Content and licensing

The application's own source is this project's work. The media it plays is not, and is
included on these terms:

- **Short films** — *Tears of Steel*, *Sintel*, *Big Buck Bunny*, *Elephants Dream* and
  *Cosmos Laundromat* are © the Blender Foundation, released under Creative Commons. The
  licences differ between them — CC BY 2.5, CC BY 3.0 and CC BY-SA 3.0 — so each item
  carries its own, and the player screen displays it rather than burying it here.
- **Cover art** is the films' own poster art, obtained from Wikimedia Commons under the same
  Creative Commons licences.
- **Live channels** are Deutsche Welle's public streams, referenced by URL and not
  redistributed. No broadcaster branding is bundled.
- **Screenshots** in this README show the above artwork and film frames, under those same
  licences.

No credentials, signing material or private endpoints are committed.
