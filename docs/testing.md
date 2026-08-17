# Testing strategy

Tests here are a design consequence, not a phase. If a component needs an elaborate mock to
test, that is usually evidence the component is holding responsibilities that belong
elsewhere.

The guiding constraint: **the interesting logic must be testable without a device and
without mocking frameworks.**

## What is tested

### Pure logic — JVM, no Android

The parts most likely to be wrong, and the cheapest to cover.

| Under test | Covers |
| --- | --- |
| Error mapping | Every Media3 error code range maps to the intended `PlayerError`, including whether it is retryable |
| Live state calculation | Live offset, at-live-edge determination including the tolerance band, window duration, seekability |
| Stream format resolution | Explicit `StreamKind` wins; inference is a fallback; an unresolvable stream fails clearly |
| Retry policy | Backoff progression, attempt limits, and which categories retry at all |

These are functions of their inputs, so the tests are tables of input and expected output.

### Player state derivation — with a real fake player

Media3 provides `SimpleBasePlayer`, a `Player` implementation designed to be driven by
supplied state. It is used to build a controllable fake player and exercise
`Player.toPlayerState()` through real transitions.

This matters: **the player mapping is tested against a genuine `Player` implementation, not
a mock.** A mocked `Player` would only prove that the mapper calls the methods the test
author expected, which is a test of the test. Snapshot mapping is what makes this possible,
because the mapper reads a player rather than accumulating events.

### Playback behaviour — Robolectric

`media3-test-utils-robolectric` provides `TestExoPlayerBuilder` and `FakeMediaSource`,
which run a real ExoPlayer on the JVM with a controllable clock. Used for behaviour that
requires an actual player:

- preparation and the transition to a ready state,
- error propagation through to the mapped error type,
- behind-live-window recovery, driven deterministically rather than by waiting for a real
  stream to misbehave.

Deterministic, offline, and fast enough to run on every commit.

### View models

Fake `PlaybackController`, `kotlinx-coroutines-test`, and Turbine for flow assertions.

Tests assert emitted state, not interactions. `verify(controller).play()` asserts an
implementation detail and breaks when the implementation improves; asserting that the state
becomes playing asserts the behaviour the user experiences.

### Compose UI

Because `:player:ui` is stateless, every control is tested by passing a `PlayerState`
literal. No player is constructed, no network is touched, and no timing is involved.

| Behaviour | Assertion |
| --- | --- |
| Loading | Loading indicator shown, controls not interactive |
| Buffering during playback | Last frame retained, subtle indicator shown |
| Error | Error message and retry action shown, with no technical detail |
| Play and pause | Correct control shown for the state, correct event emitted |
| Live indicator | Shown only when live and still broadcasting |
| Jump to live | Enabled only when behind the live edge and seeking is possible |
| Accessibility | Controls carry content descriptions and meaningful state descriptions |

This is the return on keeping the UI stateless: the hardest states to reach at runtime are
the easiest to test.

### Instrumented

One smoke test that plays a real stream on a device, verifying the parts no JVM test can:
surface attachment, actual decoding, and real network behaviour.

It is kept separate from the main test task and does not gate continuous integration. A
network-dependent test in a required build teaches a team to ignore failures, which costs
more than the test provides.

## What is not tested, and why

**Media3's own behaviour.** Tests asserting that ExoPlayer buffers or that seeking moves
the position test the library, not this project.

**Recomposition counts.** Brittle, and they measure a proxy. Recomposition is addressed by
design — separating position from player state — and validated by profiling in Phase 9.

**Trivial mappers and data classes.** A test that restates a one-line function is
maintenance with no diagnostic value.

**Coverage as a target.** Coverage is a diagnostic for finding untested areas worth
attention, not a number to optimise. Chasing a percentage produces tests written for the
metric.

## Structure

`:core:testing` holds shared fixtures: sample media, `PlayerState` builders for UI tests,
the fake `PlaybackController`, and the coroutine dispatcher rule. It is consumed only by
test source sets and never ships in the application.

Fakes are preferred over mocks throughout. A fake that implements the interface honestly is
reusable, readable, and fails when the interface changes — which is when a test should fail.

## Running the tests

```bash
./gradlew test          # unit and Robolectric tests, all modules
./gradlew lint          # Android Lint
./gradlew spotlessCheck # formatting
```

Instrumented tests require a connected device or emulator:

```bash
./gradlew connectedDebugAndroidTest
```

Continuous integration runs formatting, assembly, unit tests and lint. Instrumented tests
are run locally, because hosted runners cannot reliably decode video.
