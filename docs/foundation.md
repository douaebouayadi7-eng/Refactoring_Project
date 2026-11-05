# Douae foundation work

This first change gives both teammates one Maven build while preserving the existing Swing source layout. It does not yet refactor authentication, database connections or screen appearance.

## Baseline

- Starting commit: e3bb761f7dfcf2afa451c773547f89fe60530bc6.
- The unchanged Java sources compiled with JDK 17.0.20.1 and the original lib JARs. The compiler reported deprecated API and unchecked-operation warnings.
- Douae opened the original Login screen in IntelliJ. Database login and other journeys have not yet been verified.
- IntelliJ currently uses OpenJDK 26. The Maven build targets Java 17; both teammates should use JDK 17 for the agreed baseline unless they agree to change it.
- Before changing representative classes, record their WMC, CBO, LCOM and selected method complexity using an agreed convention. No metrics have been measured yet.
- Foundation verification: `clean verify` succeeded using IntelliJ's bundled Maven and JDK 17.0.20.1 with an isolated workspace dependency cache. All 21 original Java sources compiled. No tests exist yet. The built JAR contains Login.class and the login/dashboard image resources and does not embed the SQLite database. The vendored ResultSet2xml JAR has the same SHA-256 as the original.

## Build and run

1. Open the repository root in IntelliJ, then load pom.xml as a Maven project.
2. Set Project SDK and the Maven runner JRE to JDK 17.
3. Run the Maven lifecycle goal `clean verify` from the Maven tool window. A command-line Maven installation can instead run `mvn clean verify` from the repository root.
4. Run `Hotel.Management.System.Login` with the repository root as its working directory. Images are copied from `src/icon` into the build output.

Java sources remain under `src`; future tests go under `test`. This explicit mapping avoids moving Malak's files and keeps tests outside the production source root. JUnit 5 is configured, but this initial build adds no tests and makes no test-coverage claim. Test execution is headless; the desktop app is run separately.

The packaged JAR is currently a plain JAR, not a standalone release: it needs its dependencies and the existing database. Runnable distribution packaging belongs to the later CD work. The baseline database is not embedded in the JAR. The legacy connection still opens `hotel.db` in the working directory and does not initialize a missing schema.

## Dependencies

SQLite JDBC remains at the upstream version 3.36.0.3 for this build-only change. MySQL Connector and Apache Commons DbUtils remain in `lib` but are not Maven dependencies because none of the current sources use them.

`net.proteanit.sql.DbUtils` comes from upstream `lib/ResultSet2xml.jar`, not Apache Commons DbUtils. An identical copy is stored in `lib/maven` with project-local coordinates `hotel.legacy:resultset2xml:1.0-bundled`. This avoids system-scoped dependencies and manual installation on each teammate's machine. These coordinates describe our bundled copy; they do not imply a published upstream version. Preserve existing provenance and review redistribution/license details before the public packaged release.

IDE folders and build output are ignored. Ignore rules do not remove the original already-tracked database and WAL files from Git history; safe database initialization and distribution remain part of the following foundation work.

## Next foundation steps

Agree the Java version and database contract with Malak, add ConnectionFactory and an isolated SQLite connection test, define a safe local/demo database initialization strategy, and verify baseline journeys. Publish the shared theme API before either teammate redesigns screens. This branch is not ready for feature work until both teammates validate the agreed foundation.
