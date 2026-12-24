# SnailJob Java 17 compatibility investigation

## Confirmed build failure

The pinned RuoYi-Vue-Plus revision `835246ebeb7b70ee9b5c9b8dd20c935f736be4d2`
uses SnailJob `2.0.2`. The JDK 17 CI build fails while compiling
`ruoyi-common-job`: classes in `snail-job-client-common-2.0.2.jar` and
`snail-job-client-starter-2.0.2.jar` have class-file major version 65,
while the JDK 17 compiler accepts at most major version 61.

The SnailJob 2.0.2 source POM itself declares Java 21. SnailJob 1.10.0 is
not an automatic replacement: its published client dependencies target the
Spring Boot 3.5.7 / Spring Framework 6.2 generation, while this MOM baseline
uses Spring Boot 4.1.2.

## Candidate being tested

A dedicated CI proof-of-concept checks out the immutable SnailJob 2.0.2
source commit `cacc2b698c1880552d4b0c3582b44713dc350566`, builds only the
client starter reactor under JDK 17, and inspects every installed SnailJob
class file to ensure its class major version is no greater than 61.

This is deliberately a separate proof-of-concept. It does not yet replace
the Maven Central artifacts used by the RuoYi build. A successful source
compile and bytecode check are necessary but not sufficient for adoption.

## Adoption gates

Before using rebuilt artifacts in the MOM build:

1. Confirm the client reactor compiles and produces Java 17 bytecode.
2. Verify the effective dependency graph against Spring Boot 4.1.2 /
   Spring Framework 7.1.x; avoid mixing incompatible Spring generations.
3. Compile and test the actual RuoYi `ruoyi-common-job` integration against
   those locally installed artifacts.
4. Exercise client startup, job registration/execution, retry behavior,
   shutdown, and connectivity to the selected SnailJob server version.
5. Document artifact provenance and reproducible build instructions.

Do not upgrade the project JDK or silently downgrade SnailJob to 1.10.0
to bypass the class-file incompatibility.
