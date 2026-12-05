# Hotel Management System Refactoring

This project refactors a Java Swing desktop application backed by SQLite. Reception staff can manage guest stays, look up rooms, and find available drivers. Administrators can add employees, rooms, and drivers.

The original Swing screens combined interface code, application rules, and SQL queries. The refactoring separates these responsibilities across controllers, services, and repositories. For example, staff and administrator login share a submission procedure, and the employee screens can load records without issuing SQL queries themselves.

## Repository layout

| Folder | Contents |
| --- | --- |
| `before/` | Original application and baseline demo database |
| `after/` | Refactored application, Maven configuration, Java sources, and tests |
| `docs/` | Project notes, the [Swing theme guide](docs/swing-theme.md), and [before-and-after screenshots](docs/ui/) |

## Prerequisites

- **Git with Git LFS** to clone the repository and download the dashboard image.
- **JDK 17** to build and run the application.
- **IntelliJ IDEA or Apache Maven** to build and test the project. The desktop launch instructions below use IntelliJ IDEA and its bundled Maven runner. For terminal builds, make sure the `mvn` command is available.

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

## Build and test

From the repository root, run:

```powershell
mvn -B -f after/pom.xml clean verify
```

Alternatively, open `after/pom.xml` as a Maven project in IntelliJ IDEA, select JDK 17, and run `clean verify` in the Maven tool window. A successful run ends with **BUILD SUCCESS**. The database tests use temporary SQLite files and can run before you prepare the demo database.

## Run the desktop application

1. In IntelliJ IDEA, open `after/pom.xml` as a Maven project and select JDK 17.
2. Open `after/src/Hotel/Management/System/Login.java` and create an Application run configuration for `Hotel.Management.System.Login`.
3. In **Run → Edit Configurations**, select that configuration. Set **Working directory** to the **absolute path of the `after` folder containing your demo database**.
4. Run the saved configuration. Sign in with the staff account to reach the dashboard. Select **ADMIN** for the second sign-in or **RECEPTION** for reception tasks.

### Local demo accounts

| Login screen | Username | Password |
| --- | --- | --- |
| Staff | `test` | `test` |
| Admin | `Vivek` | `1234` |

### Find an available room

1. Sign in with the staff demo account and open **RECEPTION → Search Room**.
2. Choose a bed type, select **Only Display Available**, and click **Search**.
3. The table lists available rooms of that bed type. An empty table means there are no matches.

### Try adding a driver and finding them in Pickup

1. From the dashboard, open **ADMIN**, sign in, and select **Add Drivers**.
2. Fill in the driver's details. Enter a recognizable car name such as `Demo Car`, set **Available** to **Yes**, and click **Add**.
3. After the success message, return to the dashboard and open **RECEPTION → Pick Up Service**.
4. Find your driver under **All**. Select `Demo Car` and click **Search**. The driver should still appear, and all results should match the selected car.

**Login troubleshooting:** If the window opens but says it could not check your login, confirm that you copied the demo database files and that the saved run configuration points to `after/` as its working directory.
