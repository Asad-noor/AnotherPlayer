# Roadmap

AnotherPlayer is built in discrete phases. Each phase has a defined scope and explicit
exit criteria, and is merged only once those criteria are verifiably met.

This document is the single source of truth for what is done, what is in progress, and
what has been deliberately deferred.

| Phase | Title | Status |
| ----- | ----------------------------- | ----------- |
| 0 | Repository inspection | Complete |
| 1 | Architecture | Complete |
| 2 | Project foundation | Complete |
| 3 | Player core | Complete |
| 4 | Video playback (VOD) | Complete |
| 5 | Live playback | Complete |
| 6 | Advanced player | Next |
| 7 | MediaSession evaluation | Planned |
| 8 | Test hardening | Planned |
| 9 | Performance and reliability | Planned |
| 10 | Documentation and release polish | Planned |

---

## Phase 0 — Repository inspection

**Goal.** Establish the baseline before changing anything.

**Scope.**

- Audit the generated project: Gradle 9.4.1, AGP 9.2.1, Kotlin 2.2.10 via AGP's built-in
  Kotlin support, compileSdk 36.1, minSdk 24.
- Verify current stable dependency versions against Google Maven and Maven Central
  rather than relying on secondary sources.
- Identify repository hygiene issues to correct in the first commit.

**Exit criteria.** Toolchain constraints understood and documented; no source changes made.

**Outcome.** Two findings shaped every later phase:

- AGP 9 supplies Kotlin itself, so `kotlin-kapt` is unavailable and KSP must be pinned to
  the exact built-in Kotlin version.
- `media3-ui-compose` and `media3-ui-compose-material3` are stable as of Media3 1.11.0,
  so a Compose-first player needs no pre-release dependency.

---

## Phase 1 — Architecture

**Goal.** Decide and record the architecture before writing implementation code.

**Scope.**

- Module boundaries and the dependency rules that enforce them.
- The player abstraction boundary: what is hidden, what is deliberately exposed, and why.
- State ownership and the path from Media3 callbacks to Compose.
- Player lifecycle ownership across configuration change, backgrounding, navigation and
  process death.
- Live streaming strategy, error taxonomy and recovery policy.
- Testing strategy.
- Documentation:
  - `README.md`
  - `docs/architecture.md`
  - `docs/player-architecture.md`
  - `docs/live-streaming.md`
  - `docs/testing.md`
  - `docs/adr/` — short records for decisions with real alternatives.

**Exit criteria.** A reader can understand the module graph, the dependency direction and
the player boundary from the documentation alone, without reading source.

---

## Phase 2 — Project foundation

**Goal.** A multi-module skeleton that compiles and tests green, with no feature code.

**Scope.**

- Verify Hilt against AGP 9 before anything else is built on it.
- `build-logic` included build providing convention plugins, so module build scripts stay
  declarative rather than repeating configuration.
- Version catalog covering Media3, Hilt, KSP, Navigation, Compose, serialization and the
  test stack.
- Create every module and wire the dependency graph.
- Replace the generated template theme with a dark-first Material 3 theme.
- Repository hygiene: `.gitignore`, formatting via Spotless/ktlint, Android Lint, CI.

**Exit criteria.** `./gradlew assembleDebug` and `./gradlew test` both pass, with output
recorded in the phase report.

---

## Phase 3 — Player core

**Goal.** The reusable playback component, with no dependency on this application.

**Scope.**

- `PlaybackController` and its ExoPlayer-backed implementation.
- Immutable state model: `PlayerState`, `PlaybackState`, `LiveState`, `PlaybackPosition`.
- Playback position exposed separately from player state, so position ticks do not
  invalidate unrelated UI.
- Media source resolution driven by stream metadata, confined to a single factory.
- Error mapping from `PlaybackException` to an application-level error type.
- Playback logging behind a small interface owned by the player module.
- Unit tests written alongside the implementation, not deferred.

**Exit criteria.** The module builds and tests without any Compose or application
dependency; error mapping and live-state calculation are covered by tests.

---

## Phase 4 — Video playback (VOD)

**Goal.** First working screen: an HLS video-on-demand stream with real controls.

**Scope.**

- Stateless Compose player component built on `PlayerSurface` and the Media3 Compose state
  holders. No `PlayerView` wrapped in `AndroidView`.
- Player screen with its own view model, media catalog lookup and lifecycle handling.
- Play, pause, seek, seek forward and back, replay.
- Loading, buffering and error presentation, including retry.
- Catalog screen backed by a bundled catalog, behind a repository interface.

**Exit criteria.** A public test stream plays, pauses, seeks and survives rotation without
re-buffering.

---

## Phase 5 — Live playback

**Goal.** Live streaming treated as a first-class mode, not a flag on the VOD player.

**Scope.**

- Live detection distinguishing a live stream from a still-updating one, so the live
  indicator clears when a stream ends.
- Live offset tracking and an at-live-edge determination tolerant of the continuous
  playback-speed adjustment ExoPlayer applies near the live edge.
- Jump-to-live returning to the stream's default position.
- Sliding live window rendered correctly in the progress bar.
- Behind-live-window recovery handled inside the player module and surfaced as a
  recovering state rather than as an error.
- Bounded retry with backoff for recoverable network failures; unrecoverable errors
  surfaced immediately with a retry action.
- Rebuffering distinguished from initial buffering.

**Exit criteria.** A live stream plays, reports live offset, recovers from a forced network
interruption, and returns to the live edge after a long pause.

---

## Phase 6 — Advanced player

**Goal.** Capabilities that depend on a stable player core.

**Scope.**

- Video quality selection, including an automatic option backed by adaptive streaming.
- Audio track and subtitle track selection.
- Playback speed, disabled where it does not apply.
- Fullscreen as a state transition within the existing screen, so entering fullscreen never
  recreates the player.
- Orientation behaviour.
- Picture-in-picture, if it can be justified rather than merely demonstrated.
- Remote catalog source, proving the repository abstraction introduced in Phase 4.
- Revisit the at-live-edge tolerance against real hardware. The current band is two seconds
  around the target offset, which a device that cannot sustain the live edge will sit
  outside — correctly, but a slow device then always offers to rejoin.
- Fix the stale surface buffer left in a corner of the frame after an orientation change.
  Playback and scaling are correct either side of the change; the artefact is a `SurfaceView`
  buffer that is not reallocated on resize. Candidate fixes are Media3's `ContentFrame`,
  which manages the surface and its shutter together, or a texture-backed surface, which
  resizes cleanly at the cost of forfeiting protected-content playback.

**Exit criteria.** Track selection and fullscreen work without interrupting playback.

---

## Phase 7 — MediaSession evaluation

**Goal.** Decide, and record the decision.

Background playback is currently out of scope, so the player is owned by its view model and
released deterministically. `MediaSession` and `MediaSessionService` are therefore not
implemented. This phase records that evaluation, states the conditions that would reverse
it, and confirms that the `PlaybackController` boundary keeps the migration to a
`MediaController` a contained change.

**Exit criteria.** Decision recorded as an architecture decision record.

---

## Phase 8 — Test hardening

**Goal.** Close the gaps left by tests written during implementation.

**Scope.**

- Compose tests for the player UI, driven entirely by state fixtures.
- View model state-transition tests.
- Robolectric-backed player tests covering preparation, error propagation and live recovery.
- One instrumented playback smoke test, isolated so that network flakiness never gates CI.

**Exit criteria.** Test suite passes locally and on CI; the testing strategy document
states what is deliberately not tested.

---

## Phase 9 — Performance and reliability

**Goal.** Replace assumptions with measurements.

**Scope.**

- Recomposition audit of the player controls under active playback.
- Memory and decoder behaviour across repeated navigation into and out of the player.
- Revisit the decision to retain rather than release the player while backgrounded.
- Error-recovery behaviour under sustained poor network conditions.
- Configuration change and process death handling.

**Exit criteria.** Findings documented, with any resulting changes justified by measurement.

---

## Phase 10 — Documentation and release polish

**Goal.** Make the repository readable in minutes.

**Scope.**

- README with screenshots, architecture summary, and setup and test instructions.
- Architecture diagrams.
- Final review for secrets, machine-specific paths and generated files.
- Git history review.

**Exit criteria.** A reviewer unfamiliar with the project can build, run and understand it
from the README alone.
