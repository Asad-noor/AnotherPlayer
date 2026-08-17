# 0006 — Bundled catalog first, remote source later

**Status:** Accepted

## Context

The player needs media to play. There is no backend for this project, and building one is
outside its scope. The options are a catalog bundled in the application, or a catalog
fetched over the network from a hosted file.

## Decision

Ship a bundled catalog behind `MediaCatalogRepository`, and add a remote source in Phase 6.

## Consequences

Early phases stay focused on playback, which is the part of the project that matters. The
catalog is always available, so a demonstration cannot fail because of an unrelated network
problem.

The repository interface exists from the first commit, so the remote source is an addition
rather than a restructuring. Adding it in a later phase also demonstrates something a
single implementation cannot: that the abstraction was load-bearing rather than decorative.

The cost is that the application has no network layer until Phase 6, and a reviewer looking
at an intermediate state will not see one.

Introducing Retrofit immediately was rejected. Wiring an HTTP client, an interceptor stack
and a serialization converter to read a file inside the APK is infrastructure imitating
architecture, and the failure modes it would demonstrate would be simulated rather than
real.

## Revisit if

A backend becomes available, or Phase 6 is reached, at which point a remote source with
offline fallback is added behind the existing interface.
