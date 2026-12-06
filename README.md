# Hotel Management System Refactoring

This project refactors a Java Swing desktop application backed by SQLite. Reception staff can manage guest stays, look up rooms, and find available drivers. Administrators can add employees, rooms, and drivers.

The refactoring separates business rules into services and SQL into repositories, makes guest and room updates transactional, and reuses shared forms and layouts. Automated tests cover validation, persistence, rollback and conflicting updates.

## Repository layout

| Folder | Contents |
| --- | --- |
| `before/` | Original application and baseline demo database |
| `after/` | Refactored application, Maven configuration, Java sources and tests |
| `docs/` | Project notes, the [Swing theme guide](docs/swing-theme.md) and [before-and-after screenshots](docs/ui/) |

## Prerequisites

- **Git with Git LFS** to clone the repository and download the dashboard image.
- **JDK 17** to build and run the application.
- **Python 3** to prepare the Moroccan demo data.
- **IntelliJ IDEA or Apache Maven** to build and test the project. Terminal builds require `mvn` on your PATH.

## Setup

The commands below use Windows PowerShell. Clone the repository, then download its Git LFS assets:

```powershell
git clone https://github.com/douaebouayadi7-eng/Refactoring_Project.git
cd Refactoring_Project
git lfs pull
```

### Prepare the demo database

On a fresh checkout, close the application and run this command **once** from the repository root:

```powershell
Copy-Item .\before\hotel.db, .\before\hotel.db-wal, .\before\hotel.db-shm -Destination .\after\
```

Keep the three files together because recent database changes can be stored in the WAL file. The app uses the local copy in `after/`. Repeating this step can overwrite records you added during the demo.

Then localize that copy from the repository root:

```powershell
python .\tools\localize_demo.py .\after\hotel.db
```

The script localizes the demo data for Morocco, sets the named demo account to `Malak`, and creates a backup at `after/hotel-before-morocco.db`. The application displays amounts in **dhs**.

## Build and test

From the repository root, run:

```powershell
mvn -B -f after/pom.xml clean verify
```

Alternatively, open `after/pom.xml` as a Maven project in IntelliJ IDEA, select JDK 17, and run `clean verify` in the Maven tool window. A successful run ends with **BUILD SUCCESS**. The database tests use temporary SQLite files and can run before you prepare the demo database.

GitHub Actions runs the same build on pushes and pull requests. Open a run in the repository's **Actions** tab to download its test reports and, after a successful build, the JAR.

## Run the desktop application

If you opened the repository root in IntelliJ IDEA, select the **Hotel Management System** run configuration and click **Run**. The shared configuration in `.run/` selects the Maven module and uses `after/` as its working directory. Prepare the demo database first using the setup step above.

If you opened `after/pom.xml` as a separate project, or want to run a screen directly, configure it as follows:

1. In IntelliJ IDEA, open `after/pom.xml` as a Maven project and select JDK 17.
2. Open `after/src/Hotel/Management/System/Login.java` and create an Application run configuration for `Hotel.Management.System.Login`.
3. In **Run → Edit Configurations**, select that configuration. Set **Working directory** to the **absolute path of the `after` folder containing your demo database**.
4. Run the saved configuration. Sign in with the staff account to reach the dashboard. Select **ADMIN** for the second sign-in or **RECEPTION** for reception tasks.

### Local demo accounts

| Login screen | Username | Password |
| --- | --- | --- |
| Staff | `test` | `test` |
| Admin | `Malak` | `1234` |

## Troubleshooting

If login or other screens report database errors, check that you prepared the demo database and set the run configuration's working directory to the absolute `after/` path. The application opens `hotel.db` relative to that directory; launching from the repository root can create an empty database with missing tables. Repeating the database-copy step can overwrite your demo records.
