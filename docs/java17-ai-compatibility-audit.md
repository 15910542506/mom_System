# Java 17 compatibility audit: Snail AI boundary

Date: 2026-12-24

## Scope and pinned upstream

This audit uses the RuoYi-Vue-Plus 6.1.0 submodule commit
`835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`. The MOM runtime and CI
baseline remains Java 17. No JDK upgrade or feature removal is authorized
by this audit.

## Confirmed dependency graph

- The upstream root POM sets `snailai.version=1.1.1`.
- `ruoyi-common/ruoyi-common-ai` depends on
  `snail-ai-agent-chat-starter`,
  `snail-ai-agent-executor-starter`, and
  `snail-ai-openapi-starter`.
- The pinned CI build reports class-file major version 65 in the agent
  executor and OpenAPI starter artifacts. Java 17 accepts major version 61.
- `ruoyi-modules/ruoyi-ai` depends on `ruoyi-common-ai`.
- `ruoyi-admin` directly depends on `ruoyi-ai`. Consequently the
  complete upstream admin application reactor cannot currently compile
  under Java 17 with the published Snail AI 1.1.1 artifacts.
- The separate `ruoyi-extend/ruoyi-snailai-server` module depends on
  `snail-ai-starter`; its pinned Dockerfile explicitly selects
  `bellsoft/liberica-openjdk-rocky:21.0.13-cds`.

The `snail-ai.enabled` property conditionally activates configuration,
but it does not remove compile-time imports or Maven dependencies. Turning
the property off is therefore not a Java 17 compatibility solution.

## Workflow CI scope correction

The pinned `ruoyi-workflow` POM depends on common push, doc, mail, SMS,
MyBatis, web, log, Excel, translation, security, API, Warm-Flow, and
LiteFlow modules. It does not depend on `ruoyi-common-ai` or SnailJob.
The workflow-governance CI job builds only the workflow dependency
reactor with `-pl ruoyi-modules/ruoyi-workflow -am`; Maven's dependency
closure does not include the unrelated AI module, so no explicit exclusion
is needed. This is a targeted workflow verification, not a full backend build.

The Java 17 backend compatibility job compiles the independently selectable
system, job, and workflow module dependency closures. It is deliberately
scoped as a core-module compatibility check; it does not claim that the full
admin application builds. The RuoYi integration job installs the workflow
dependency reactor before compiling the MOM adapter, rather than installing
the entire upstream reactor and failing in the unrelated AI module.

The SnailJob source build remains in backend/integration jobs where its
client is actually needed. Maven Wagon retry is enabled there to tolerate
transient Maven Central HTTP 429 responses; retries do not mask compilation
or dependency errors.

## Required Java 17-preserving architecture investigation

The full application still needs a supported resolution for the AI feature.
The leading architecture candidate is to keep the MOM Java 17 application
as the authentication, tenant, and business boundary, and move Snail AI
behind a versioned HTTP API. A Java 17-compatible MOM adapter would call
that API; it must not load Snail AI Java 21 classes in-process.

Before implementation, verify:

1. Whether any released Snail AI version is genuinely Java 17 bytecode
   compatible and also compatible with this Spring Boot 4.1.2 / Spring
   Framework 7 baseline. Do not infer compatibility from a version number.
2. Whether the existing Snail AI server API supports tenant-scoped user
   registration, chat, agent execution, and authorization without trusting
   caller-supplied user or tenant identifiers.
3. Whether the independent AI service can run on Java 17. If it requires
   Java 21, that conflicts with the project's stated Java 17 baseline and
   must be presented as an explicit architecture decision, not silently
   adopted.
4. How user identity, tenant identity, organization scope, audit trace,
   rate limits, secrets, and data retention are enforced across the HTTP
   boundary.
5. How to preserve the current AI endpoints and frontend behavior during
   migration, with contract tests and a rollback plan.

## Current status

- Confirmed: full admin build is blocked by Java 21 Snail AI artifacts.
- Confirmed: independent upstream Snail AI server is configured for JDK 21.
- Confirmed: workflow module does not require the AI module.
- Not yet implemented: HTTP adapter, tenant-safe API contract, AI service
  runtime compatibility, or end-to-end AI migration.
- Production readiness: not established.
