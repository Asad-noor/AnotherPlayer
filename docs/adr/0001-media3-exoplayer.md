# 0001 — Media3 ExoPlayer for playback

**Status:** Accepted

## Context

The application needs adaptive HLS playback, live streaming, track selection and a path to
background playback. Android offers `MediaPlayer`, the standalone ExoPlayer library, and
AndroidX Media3.

## Decision

Use AndroidX Media3 with ExoPlayer, pinned to the current stable release.

`MediaPlayer` does not support adaptive streaming in any usable form, exposes no track
selection, and has device-dependent behaviour that makes live playback impractical.

The standalone `com.google.android.exoplayer2` library is end of life. It receives no
further development, and Media3 is its supported continuation.

Media3 additionally provides `MediaSession`, `MediaController` and Compose-first UI
components under one versioned surface, which keeps a later move to background playback
inside the same library rather than across an integration boundary.

## Consequences

Media3 is a large dependency with a fast release cadence, so versions are pinned in the
version catalog and upgraded deliberately rather than automatically.

`media3-ui-compose` reached stable recently, so its API is newer than the rest of the
library. Usage of it is confined to `:player:ui`, which limits the cost of an API change to
one module.

Only the artifacts actually used are declared. Formats that are not supported yet, such as
DASH, are not carried as unused dependencies.

## Revisit if

Media3 stops being the supported playback library for Android, or a requirement appears
that it cannot serve.
