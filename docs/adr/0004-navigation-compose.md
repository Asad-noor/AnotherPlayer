# 0004 — Navigation Compose rather than Navigation 3

**Status:** Accepted

## Context

The application needs navigation between a catalog screen and a player screen, with typed
arguments. AndroidX offers Navigation Compose, which is stable, and Navigation 3, a
redesigned library that is in alpha.

Navigation 3 addresses genuine shortcomings of the older library, particularly around back
stack ownership and adaptive layouts, and it is the direction the platform is moving.

## Decision

Use Navigation Compose, with type-safe routes declared as serializable types.

## Consequences

Navigation is stable, documented and familiar to any reviewer, and typed routes remove the
string-keyed argument handling that older Navigation Compose code is criticised for.

The cost is that the application does not demonstrate the newer library, and will need a
migration if Navigation 3 becomes the recommended default.

Navigation 3 was rejected on maturity. A repository whose stated purpose is to demonstrate
production engineering practice undermines that claim by depending on an alpha library for
a core concern. The navigation surface here is two destinations, so the newer library's
advantages would not be visible anyway, and its API may still change before release.

## Revisit if

Navigation 3 reaches stable, or the navigation requirements grow to include adaptive
multi-pane layouts where its model is a material advantage.
