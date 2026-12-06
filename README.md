# Hotel Management System Refactoring

A Java Swing desktop application for managing guest stays, rooms, staff and transport. Reception staff check guests in and out and look up hotel records. Administrators sign in separately to add rooms, employees and drivers. The demo runs locally with SQLite.

## What changed

The original screens mixed layout, business rules and SQL. `Employee` and `Manager` repeated table code, and staff and administrator login repeated the same form handling. The refactored screens share table and login code, controllers load records, services handle business rules, and repositories handle SQL. Guest and room changes now share a transaction so a failed operation can roll back its changes. Automated tests cover validation, authentication, filtering and database updates.

| Directory | Contents |
| --- | --- |
| [before/](before/) | Original source and baseline demo database |
| [after/](after/) | Refactored application, Maven build and JUnit tests |
| [docs/](docs/) | [Swing theme guide](docs/swing-theme.md) and [before-and-after screenshots](docs/ui/) |

## Prerequisites

- **Git with Git LFS** for the dashboard image.
- **JDK 17** to compile and run the application.
- **Python 3** to prepare the Moroccan demo data.
- **IntelliJ IDEA or Apache Maven** to build and test. Terminal builds require `mvn` on your PATH.

## Get the project

Run these commands in Windows PowerShell:

```powershell
git clone --branch main https://github.com/douaebouayadi7-eng/Refactoring_Project.git
cd Refactoring_Project
git lfs pull
```

## Build and test

From the repository root, run:

```powershell
mvn -B -f after/pom.xml clean verify
```

Alternatively, open [after/pom.xml](after/pom.xml) as a Maven project in IntelliJ, select JDK 17 and run `clean verify` in the Maven tool window. A successful build ends with **BUILD SUCCESS**. Tests use temporary SQLite files, so you can run them before preparing the demo.

GitHub Actions runs the same build on pushes and pull requests. Open a run in the repository's **Actions** tab to download its test reports and, after a successful build, the JAR.

## Prepare the demo database

On a fresh checkout, close the application and run the following from the repository root. Copy all three database files together because the write-ahead log can contain recent changes. Repeating the copy can overwrite local demo records.

```powershell
Copy-Item .\before\hotel.db, .\before\hotel.db-wal, .\before\hotel.db-shm -Destination .\after\
python .\tools\localize_demo.py .\after\hotel.db
```

The script changes the demo names, locations, cars and identity labels to Moroccan examples. It sets the named demo account to `Admin` and creates a backup at `after/hotel-before-morocco.db`. The application displays amounts in **dhs**.

## Run the demo in IntelliJ

1. Import `after/pom.xml` as a Maven project and select JDK 17.
2. If you opened the repository root, select the shared **Hotel Management System** run configuration. If you opened `after/` separately, go to **Run → Edit Configurations → + → Application**. Select the Maven module, set **Main class** to `Hotel.Management.System.Login`, and set **Working directory** to the absolute path of the `after` folder containing your demo database.
3. Run the configuration and sign in with the staff account. Choose **RECEPTION** for guest services or **ADMIN** for a second sign-in.

| Local demo account | Username | Password |
| --- | --- | --- |
| Staff | `test` | `test` |
| Administrator | `Admin` | `1234` |

## Using the application

| Area | What to try |
| --- | --- |
| Guest stays | In **RECEPTION**, open **New Customer Form** to check in a guest. Use **Customer Info** to view the record and **Check Out** when the stay ends. |
| Rooms | In **RECEPTION → Search Room**, choose a bed type, select **Only Display Available**, and click **Search**. Administrators can add a room through **ADMIN → Add Room**. |
| Staff | Use **ADMIN → Add Employee** to enter an employee. In **RECEPTION**, open **All Employee Info** for the full list or **Manager Info** for managers. |
| Transport | Use **ADMIN → Add Drivers** to register a driver with **Available** set to **Yes**. In **RECEPTION → Pick Up Service**, select the car name and click **Search**. |

## Troubleshooting

If login or other screens report database errors, check that you prepared the demo database and that the run configuration's working directory points to `after/`. Starting in the repository root can cause SQLite to open an empty database there.
