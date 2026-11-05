# Hotel Management System: Before and After

This repository compares the original Java Swing hotel management system with its refactored version.

- `before/` preserves the original project. Keep this version unchanged as the comparison baseline.
- `after/` is reserved for the future refactored implementation. No original project files are copied here.

The original source code and image resources (`src/`), JAR dependencies (`lib/`), VS Code configuration (`.vscode/`), database files, and README are preserved in `before/`.

## Open and run the original version

Open `before/` as the project folder in VS Code to apply its Java source paths and library settings.

Use a Java JDK and run `Hotel.Management.System.Splash`. Set the working directory to `before/` so the application finds its `hotel.db`.

The original SQLite database files (`hotel.db`, `hotel.db-wal`, and `hotel.db-shm`) are preserved together in `before/`.

See `before/README.md` for the original application documentation. Add the refactored implementation and its run instructions to `after/` when ready.

## Compare the versions

Once `after/src/` exists, compare the source code from the repository root with:

```sh
git diff --no-index -- before/src after/src
```

This command shows the source changes; Git returns exit code 1 when differences exist.
