"""Use Moroccan demo details like names, car brands, currency etc."""

import argparse
from contextlib import closing
from pathlib import Path
import sqlite3


CUSTOMERS = {
    "Kaali Ram Mandal": "Hamza El Amrani",
    "Murad Hashmi": "Mehdi Idrissi",
    "Kishor Kumar": "Omar Bennani",
}

EMPLOYEES = {
    "Rahul Bose": "Yassine Alaoui",
    "Shyam Manohar": "Hamza Bennani",
    "Girish Rai": "Othmane El Fassi",
    "Raghav Verma": "Karim Berrada",
    "Preeti Bhagat": "Salma Idrissi",
    "Abhishek Mukherjee": "Ayoub Benjelloun",
    "Aarti Chauhan": "Nadia El Amrani",
    "Kamlesh Chand": "Amine Tazi",
    "Sukmar": "Reda Benali",
    "Chiraag": "Adil El Mansouri",
    "Saantanu Bansal": "Anas Chraibi",
    "Rosy Dsouza": "Imane Alami",
    "Gopal Krishna": "Hicham Rahmouni",
}

DRIVERS = {
    "Subhas kumar": ("Soufiane El Idrissi", "Casablanca-Voyageurs"),
    "Bhandari": ("Nabil Bennani", "Rabat-Ville"),
    "Sonu Yadav": ("Rachid El Amrani", "Marrakech"),
    "Pushkar Nath": ("Khalid Alami", "Fes"),
    "Paras Kumar": ("Tarik Berrada", "Tanger-Ville"),
    "Suraj Chaudhary": ("Walid Benali", "Agadir"),
    "Chirag Paswan": ("Ismail El Fassi", "Meknes"),
    "Mukul Nag": ("Driss Chraibi", "Oujda"),
    "Murshad": ("Mourad Tazi", "Kenitra"),
    "Giriraj Singh": ("Abdelilah Alaoui", "Tetouan"),
    "Manisa Neogi": ("Houda Idrissi", "El Jadida"),
    "Shivam Sharma": ("Younes El Mansouri", "Beni Mellal"),
}

CARS = {
    ("Suzuki", "Swift"): ("Dacia", "Logan"),
    ("Kia", "Sentioz"): ("Renault", "Clio"),
    ("Renault", "Krizo"): ("Dacia", "Sandero"),
    ("Kia", "Sonet"): ("Renault", "Captur"),
    ("Maruti", "Suzuki"): ("Dacia", "Duster"),
    ("Hyundai", "Duster"): ("Dacia", "Duster"),
    ("Kia", "Seltos"): ("Dacia", "Logan"),
    ("Mahindra", "Bolero"): ("Renault", "Express"),
    ("Kia", "Duster"): ("Peugeot", "208"),
    ("Kia", "Sonnet"): ("Peugeot", "2008"),
}


def changes_for(table, row):
    name = row["name"] if "name" in row.keys() else None
    if table == "customer":
        changes = {}
        if name in CUSTOMERS:
            changes.update(name=CUSTOMERS[name], country="Morocco")
        if row["document"] in ("Aadhar Card", "Aadhaar Card", "Voter ID"):
            changes["document"] = "CIN"
        return changes
    if table == "employee" and name in EMPLOYEES:
        new_name = EMPLOYEES[name]
        return {"name": new_name, "email": new_name.lower().replace(" ", ".") + "@example.com"}
    if table == "driver":
        changes = {}
        if name in DRIVERS:
            new_name, location = DRIVERS[name]
            changes.update(name=new_name, loc=location)
        demo_names = set(DRIVERS) | {details[0] for details in DRIVERS.values()}
        car = CARS.get(((row["carc"] or "").strip(), (row["carn"] or "").strip()))
        if name in demo_names and car:
            changes.update(carc=car[0], carn=car[1])
        return changes
    if table in ("admin", "login") and row["username"] == "Vivek":
        return {"username": "Malak"}
    return {}


def localize(database, backup=None):
    database = Path(database).resolve()
    original = Path(__file__).resolve().parents[1] / "before" / "hotel.db"
    if database == original.resolve():
        raise ValueError("Use the working copy in after; keep the original database unchanged.")
    backup = Path(backup).resolve() if backup else database.with_name("hotel-before-morocco.db")
    uri = database.as_uri() + "?mode=rw"
    with closing(sqlite3.connect(uri, uri=True, timeout=5)) as connection:
        connection.row_factory = sqlite3.Row
        connection.execute("PRAGMA foreign_keys = ON")
        connection.execute("BEGIN IMMEDIATE")
        try:
            plan = []
            for table in ("customer", "employee", "driver", "admin", "login"):
                for row in connection.execute(f'SELECT rowid AS _rowid, * FROM "{table}"'):
                    changes = changes_for(table, row)
                    if changes:
                        plan.append((table, row["_rowid"], changes))
            if not plan:
                connection.rollback()
                return 0, None
            if backup.exists():
                raise FileExistsError(f"Backup already exists: {backup}. Use --backup with a new filename.")
            with closing(sqlite3.connect(database.as_uri() + "?mode=ro", uri=True)) as source:
                with closing(sqlite3.connect(backup)) as destination:
                    source.backup(destination)
            for table, rowid, changes in plan:
                assignments = ", ".join(f'"{column}" = ?' for column in changes)
                result = connection.execute(
                    f'UPDATE "{table}" SET {assignments} WHERE rowid = ?',
                    (*changes.values(), rowid),
                )
                if result.rowcount != 1:
                    raise RuntimeError("A demo record could not be updated.")
            if connection.execute("PRAGMA quick_check").fetchone()[0] != "ok":
                raise RuntimeError("Database check failed; changes were rolled back.")
            connection.commit()
            return len(plan), backup
        except BaseException:
            connection.rollback()
            raise


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("database", type=Path)
    parser.add_argument("--backup", type=Path)
    args = parser.parse_args()
    changed, backup = localize(args.database, args.backup)
    print(f"Updated {changed} demo records. Backup: {backup}" if changed else "Demo data is already localized.")
