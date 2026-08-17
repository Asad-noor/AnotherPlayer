# 0007 — Working within AGP 9 built-in Kotlin and its KSP constraint

**Status:** Accepted

## Context

AGP 9 supplies Kotlin itself, so the `org.jetbrains.kotlin.android` plugin is not applied.
Two consequences follow.

`kapt` is incompatible with built-in Kotlin, so KSP is the only annotation processor
available. This is fine — Hilt supports KSP — but it removes the fallback that most
existing Android setups rely on.

More awkwardly, built-in Kotlin rejects source directories registered through the
`kotlin.sourceSets` DSL, and KSP registers its generated sources exactly that way. The
build fails during configuration:

```
Using kotlin.sourceSets DSL to add Kotlin sources is not allowed with built-in Kotlin.
Kotlin source set 'debug' contains: [.../generated/ksp/debug/kotlin, .../generated/ksp/debug/java]
```

KSP fixed this in 2.3.4. That release is on the Kotlin 2.3 line, and AGP bundles Kotlin
2.2.10 with KSP 2.2.10-2.0.2 — verified in the published POMs for AGP 9.2.1, 9.3.0 and
9.4.0-rc01. Upgrading AGP therefore does not resolve it, and upgrading KSP alone would put
the processor ahead of the compiler that AGP provides.

## Decision

Set `android.disallowKotlinSourceSets=false` in `gradle.properties`, with a comment
recording the reason and the condition for removal.

## Consequences

KSP works, and Hilt's full pipeline — including the `ComponentTreeDeps` generation that was
broken in Hilt 2.59 on AGP 9 — was verified end to end against Hilt 2.60.1 before any
module structure was built on it.

The flag relaxes a validation whose purpose is to catch hand-written `kotlin.sourceSets`
usage. This project has none, so the check is only firing on KSP's generated output. AGP
reports the setting as experimental on every configuration, which is noise but accurate.

The alternatives were worse. Opting out of built-in Kotlin and reapplying the Kotlin Android
plugin would work, but built-in Kotlin becomes mandatory in AGP 10, so it trades a comment
today for a migration later. Forcing KSP 2.3.x onto a Kotlin 2.2.10 compiler inverts the
supported pairing. Dropping Hilt to avoid annotation processing entirely would be a large
architectural change made for a build flag.

The related fix in the same area: `androidx.core` 1.19.0 requires compiling against API 37,
so `compileSdk` moved from the generated 36.1 to 37, and `targetSdk` moved with it.

## Revisit if

AGP bundles KSP 2.3.4 or newer, at which point the flag should be removed and the build
re-verified. See https://github.com/google/ksp/issues/2729
