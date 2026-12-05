# Hotel Management System Refactoring

A Java Swing desktop application for managing guest stays, rooms, staff, and transport. Reception staff use it to check guests in and out and look up hotel records. Administrators sign in separately to add rooms, employees, and drivers. The demo runs locally with SQLite.

## What changed

In the original application, screens such as `Employee` and `Manager` built their own tables and queried the database directly. The refactored screens share a display, a controller loads the records, and a repository handles the SQL. Staff and administrator login also share a submission procedure, with each screen supplying its own authentication step. These changes make it possible to test rules such as manager filtering and administrator access without opening a window.

| Directory | Contents |
| --- | --- |
| [before/](before/) | Original source and baseline demo database |
| [after/](after/) | Refactored application, Maven build, and JUnit tests |
| [docs/](docs/) | [Swing theme guide](docs/swing-theme.md) and [before-and-after screenshots](docs/ui/) |

## Prerequisites

- **Git with Git LFS** for the dashboard image.
- **JDK 17** to compile and run the application.
- **IntelliJ IDEA or Apache Maven** to build and test. The desktop launch steps below use IntelliJ and its bundled Maven.

## Get the project

Run these commands in Windows PowerShell to try the version documented on this branch:

```powershell
git clone --branch feature/douae-foundation https://github.com/douaebouayadi7-eng/Refactoring_Project.git
cd Refactoring_Project
git lfs pull
```

## Build and test

Open [after/pom.xml](after/pom.xml) as a Maven project in IntelliJ, select JDK 17, and run `clean verify` in the Maven tool window. With Maven installed separately, the equivalent command from the repository root is:

```powershell
mvn -B -f after/pom.xml clean verify
```

A successful build ends with **BUILD SUCCESS**. The database tests use temporary SQLite files, so you can run them before preparing the demo.

## Run the demo in IntelliJ

1. **Prepare the database once.** On a fresh checkout, close the application and run the following from the repository root. Copy all three files together because the write-ahead log can contain recent changes. Repeating the copy can overwrite local demo records.

   ```powershell
   Copy-Item .\before\hotel.db, .\before\hotel.db-wal, .\before\hotel.db-shm -Destination .\after\
   ```

2. **Create the run configuration.** In **Run → Edit Configurations**, click **+ → Application**. Select the module imported from `after/pom.xml`, set **Main class** to `Hotel.Management.System.Login`, and set **Working directory** to the absolute path of the `after` folder that contains your copied database.
3. **Sign in.** Run the configuration and use the staff account to reach the dashboard. Choose **RECEPTION** for guest services or **ADMIN** for a second sign-in.

| Local demo account | Username | Password |
| --- | --- | --- |
| Staff | `test` | `test` |
| Administrator | `Vivek` | `1234` |

## Using the application

| Area | What to try |
| --- | --- |
| Guest stays | In **RECEPTION**, open **New Customer Form** to check in a guest. Use **Customer Info** to view the record and **Check Out** when the stay ends. |
| Rooms | In **RECEPTION → Search Room**, choose a bed type, select **Only Display Available**, and click **Search**. Administrators can register a room through **ADMIN → Add Room**. |
| Staff | Use **ADMIN → Add Employee** to enter an employee. In **RECEPTION**, open **All Employee Info** for the full list or **Manager Info** for managers. |
| Transport | Use **ADMIN → Add Drivers** to register an available driver. In **RECEPTION → Pick Up Service**, select the car name and click **Search**. |

**If login reports a database setup error**, check that the run configuration points to the `after` folder containing the demo database. Starting in the repository root can cause SQLite to open an empty database there.
