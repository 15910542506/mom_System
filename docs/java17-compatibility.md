# Java 17 compatibility baseline

MOM's supported Java baseline is Java 17. CI and host builds must use a Java 17 JDK and compile MOM modules with release 17.

## Pinned RuoYi-Vue-Plus compatibility

The pinned upstream revision `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2` contains Java 21-only APIs in `ThreadUtils` (virtual-thread executor and AutoCloseable executor use) and `TreeBuildUtils` (`List.getFirst()`).

Run `./scripts/apply-java17-upstream-patches.sh` after initializing submodules and before Maven builds. The script performs exact-source checks, refuses unexpected source drift, and is idempotent. It modifies only the checked-out submodule working tree; the upstream gitlink remains pinned.

The thread helper retains its public API but uses a bounded fixed platform-thread pool, sized to the smaller of task count and available processors. This intentionally substitutes for virtual threads and must be load-tested in the target deployment environment.

CI applies this same source transformation before backend, workflow-governance and RuoYi adapter builds. Do not claim upstream itself supports Java 17; this repository carries the compatibility adaptation.
