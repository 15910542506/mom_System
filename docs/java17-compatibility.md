# Java 17 compatibility baseline

MOM's supported Java baseline is Java 17. CI and host builds must use a Java 17 JDK and compile MOM modules with release 17.

## Pinned RuoYi-Vue-Plus compatibility

The pinned upstream revision `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2` contains Java 21-only APIs in:

- `ThreadUtils`: virtual-thread executor factory and try-with-resources for `ExecutorService`.
- `TreeBuildUtils`: `List.getFirst()`.

The repository keeps the minimal compatibility patch in `patches/ruoyi-vue-plus-java17.patch`. Apply it after initializing the submodule and before any Maven build:

```bash
git submodule update --init --recursive
./scripts/apply-java17-upstream-patches.sh
cd framework/ruoyi-vue-plus
./mvnw -B -Djava.version=17 -DskipTests package
```

The thread helper keeps its existing public method names for source compatibility, but uses a bounded fixed platform-thread pool sized to the smaller of task count and available processors. This is a deliberate Java 17 behavior substitution for virtual threads; load and throughput must be benchmarked in the target deployment environment.

Do not edit the submodule's checked-in commit or claim upstream itself supports Java 17. The patch is applied in the working tree and is reproducible from this repository. CI applies the exact same patch before backend, workflow-governance and RuoYi adapter builds.
