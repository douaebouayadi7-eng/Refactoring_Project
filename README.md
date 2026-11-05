# Hotel Management System: Before and After

This repository compares the original Java Swing hotel management system with its refactored version.

- `before/` preserves the original project. Keep this version unchanged as the comparison baseline.
- `after/` contains the working application with Douae's initial Maven and database connection foundation. The existing screens are copied from the baseline and have not yet been refactored.

The original source code and image resources (`src/`), JAR dependencies (`lib/`), VS Code configuration (`.vscode/`), database files, and README are preserved in `before/`.

## Open and run the original version

Open `before/` as the project folder in VS Code to apply its Java source paths and library settings.

Use a Java JDK and run `Hotel.Management.System.Splash`. Set the working directory to `before/` so the application finds its `hotel.db`.

The original SQLite database files (`hotel.db`, `hotel.db-wal`, and `hotel.db-shm`) are preserved together in `before/`.

See `before/README.md` for the original application documentation.

## Build and run the foundation version

Use JDK 17 and open `after/pom.xml` as a Maven project in IntelliJ. Run `mvn -f after/pom.xml clean verify` from the repository root, or run `clean verify` in the Maven tool window. Two isolated SQLite integration tests verify the new connection factory; the GUI still uses the legacy Connect class.

Run `Hotel.Management.System.Login` with `after/` as its working directory. For a local baseline run, with the application closed, copy `before/hotel.db` and its accompanying `hotel.db-wal` and `hotel.db-shm` files into `after/`. Those local copies are ignored by Git; safe automatic database initialization is not implemented yet. The built JAR is not yet a standalone distribution.

Git LFS is used for the dashboard image in both versions. Use `git lfs pull` after checkout if the image files are only text pointers. See `docs/foundation.md` for the database contract, verification evidence and remaining work.

## Compare the versions

Once `after/src/` exists, compare the source code from the repository root with:

```sh
git diff --no-index -- before/src after/src
```

This command shows the source changes; Git returns exit code 1 when differences exist.
