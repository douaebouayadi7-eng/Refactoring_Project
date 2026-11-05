# Douae foundation work

The foundation gives both teammates one Maven build under `after/`, with a tested database connection contract. Existing screens still use the legacy Connect class; authentication and screen appearance have not yet been refactored. Malak's `before/` application remains unchanged.

## Baseline

- Starting commit: e3bb761f7dfcf2afa451c773547f89fe60530bc6.
- The unchanged Java sources compiled with JDK 17.0.20.1 and the original lib JARs. The compiler reported deprecated API and unchecked-operation warnings.
- Douae opened the original Login screen in IntelliJ. Database login and other journeys have not yet been verified.
- Douae switched the IntelliJ project SDK to JDK 17 and reported Maven verification with 2 tests, 0 failures and 0 errors. Both teammates should use JDK 17 for the agreed baseline unless they agree to change it.
- Before changing representative classes, record their WMC, CBO, LCOM and selected method complexity using an agreed convention. No metrics have been measured yet.
- Foundation verification: `clean verify` succeeded using IntelliJ's bundled Maven and JDK 17.0.20.1 with an isolated workspace dependency cache. All 21 original Java sources compiled. No tests exist yet. The built JAR contains Login.class and the login/dashboard image resources and does not embed the SQLite database. The vendored ResultSet2xml JAR has the same SHA-256 as the original.
- After integration into `after/`, `clean verify` passed again with JDK 17: 23 production sources compiled, 2 tests ran, 0 failures and 0 errors. No tracked files under `before/` were changed.

## Build and run

1. Open `after/` in IntelliJ, then load its pom.xml as a Maven project.
2. Set Project SDK and the Maven runner JRE to JDK 17.
3. Run the Maven lifecycle goal `clean verify` from the Maven tool window. A command-line Maven installation can instead run `mvn clean verify` from `after/`, or `mvn -f after/pom.xml clean verify` from the repository root.
4. Run `Hotel.Management.System.Login` with `after/` as its working directory. Images are copied from `after/src/icon` into the build output.

Within `after/`, Java sources are under `src` and tests under `test`. This explicit mapping keeps tests outside the production source root. JUnit 5 runs two SQLite integration tests for persistence across connections and foreign-key configuration. Test execution is headless; the desktop app is run separately. These tests do not verify authentication or the legacy application database schema.

`Hotel.infrastructure.db.ConnectionFactory` declares `Connection open() throws SQLException`. `SqliteConnectionFactory` accepts a database Path, opens a fresh connection, sets a 5-second busy timeout and enables foreign keys. Callers own and close the returned connection. Guest/room transactions must reuse one connection across their repository writes; do not open one connection per write within a transaction. The existing Connect class and GUI callers have not been migrated.

The packaged JAR is currently a plain JAR, not a standalone release: it needs its dependencies and the existing database. Runnable distribution packaging belongs to the later CD work. The baseline database is not embedded in the JAR. The legacy connection still opens `hotel.db` in the working directory and does not initialize a missing schema. For local baseline runs with the app closed, copy the original `before/hotel.db` and its accompanying sidecar files into `after/`; these local copies are ignored. They have been copied for this workspace. A clean checkout still needs this manual setup until safe initialization is implemented.

## Dependencies

SQLite JDBC remains at the upstream version 3.36.0.3 for this build-only change. MySQL Connector and Apache Commons DbUtils remain in `lib` but are not Maven dependencies because none of the current sources use them.

`net.proteanit.sql.DbUtils` comes from upstream `lib/ResultSet2xml.jar`, not Apache Commons DbUtils. An identical copy is stored in `lib/maven` with project-local coordinates `hotel.legacy:resultset2xml:1.0-bundled`. This avoids system-scoped dependencies and manual installation on each teammate's machine. These coordinates describe our bundled copy; they do not imply a published upstream version. Preserve existing provenance and review redistribution/license details before the public packaged release.

IDE folders and build output are ignored. Ignore rules do not remove the original already-tracked database and WAL files from Git history; safe database initialization and distribution remain part of the following foundation work.

## Next foundation steps

Review Java 17 and the database contract with Malak, define a safe local/demo database initialization strategy, and verify baseline journeys. Publish the shared theme API before either teammate redesigns screens. This is an initial foundation slice, not completion of D7 or the full G0 gate.
