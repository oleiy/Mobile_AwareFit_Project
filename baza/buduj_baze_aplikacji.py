"""Buduje plik bazy dla aplikacji: schemat z docs/projekt_bazy.sql + słownik z baza/awarefit.db.

Uruchomienie (w katalogu głównym projektu):  python baza/buduj_baze_aplikacji.py
Wynik: android/app/src/main/assets/database/awarefit.db (plik jest tworzony od nowa).
baza/awarefit.db jest tylko czytana.
"""
import os
import sqlite3
from pathlib import Path

FOLDER = Path(__file__).resolve().parent
PROJEKT = FOLDER.parent
ZRODLO = FOLDER / "awarefit.db"
SCHEMAT = PROJEKT / "docs" / "projekt_bazy.sql"
WYNIK = PROJEKT / "android" / "app" / "src" / "main" / "assets" / "database" / "awarefit.db"

# Wersja bazy w aplikacji (AppDatabase.version). Rośnie dopiero po wydaniu, razem z migracją.
WERSJA = 1

BARKI = {"front_delt", "side_delt", "rear_delt"}
# Nazwy partii inne niż nazwa mięśnia w słowniku.
NAZWY_PARTII = {"shoulders": "Barki", "chest": "Klatka piersiowa"}
DOL_CIALA = {"quads", "hamstrings", "glutes", "adductors", "calves"}
# Cel serii tygodniowo na partię (W-7); cel jednego dnia to połowa.
CEL_MIN, CEL_MAX = 10, 20

# Te tabele mają w obu bazach takie same kolumny.
BEZ_ZMIAN = [
    "movement", "muscle_region", "muscle_function", "equipment", "movement_pattern", "log_type",
]
CZCIONKA = (
    "The Poppins Project Authors",
    "SIL Open Font License 1.1",
    "https://openfontlicense.org",
    "https://github.com/itfoundry/Poppins",
    "czcionka Poppins, bez zmian",
)


def przenies_partie(db):
    """16 mięśni dostaje 14 partii; „Barki” to jedna partia z obrazkiem bocznej części."""
    miesnie = db.execute(
        "SELECT id, code, name_pl, sort_order, image_path, attribution_id FROM z.muscle ORDER BY sort_order"
    ).fetchall()
    obrazki = {kod: (obraz, zrodlo) for _, kod, _, _, obraz, zrodlo in miesnie}
    partie = {}
    for id_, kod, nazwa, kolejnosc, _, _ in miesnie:
        partia = "shoulders" if kod in BARKI else kod
        if partia not in partie:
            partie[partia] = len(partie) + 1
            obraz, zrodlo = obrazki["side_delt" if partia == "shoulders" else kod]
            nazwa_partii = NAZWY_PARTII.get(partia, nazwa[0].upper() + nazwa[1:])
            db.execute(
                "INSERT INTO muscle_group VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                (partie[partia], partia, nazwa_partii, partia in DOL_CIALA, partie[partia],
                 CEL_MIN, CEL_MAX, obraz, zrodlo),
            )
        db.execute("INSERT INTO muscle VALUES (?, ?, ?, ?, ?)", (id_, partie[partia], kod, nazwa, kolejnosc))


def przenies_slownik(db):
    db.execute("INSERT INTO attribution SELECT * FROM z.attribution")
    db.execute(
        "INSERT INTO attribution (author, license, license_url, source_url, changes) VALUES (?, ?, ?, ?, ?)",
        CZCIONKA,
    )
    przenies_partie(db)
    for tabela in BEZ_ZMIAN:
        db.execute(f"INSERT INTO {tabela} SELECT * FROM z.{tabela}")
    # Dla własnych ćwiczeń użytkownika, żeby nie dostawały fałszywego sprzętu ani wzorca.
    for tabela in ("equipment", "movement_pattern"):
        db.execute(f"INSERT INTO {tabela} (code, name_pl) VALUES ('other', 'inny')")
    db.execute("INSERT INTO exercise SELECT *, NULL FROM z.exercise")
    for tabela in ("exercise_muscle", "exercise_function", "exercise_image"):
        db.execute(f"INSERT INTO {tabela} SELECT * FROM z.{tabela}")


def sprawdz(db):
    def ile(baza, tabela):
        return db.execute(f"SELECT COUNT(*) FROM {baza}.{tabela}").fetchone()[0]

    for tabela in ("exercise", "exercise_muscle", "exercise_function", "exercise_image", "muscle"):
        if ile("main", tabela) != ile("z", tabela):
            raise SystemExit(f"Błąd: tabela {tabela} ma inną liczbę wierszy niż źródło")
    if ile("main", "muscle_group") != 14:
        raise SystemExit("Błąd: powinno być 14 partii")
    if ile("main", "user"):
        raise SystemExit("Błąd: gotowa baza nie może zawierać danych użytkownika")
    if db.execute("PRAGMA foreign_key_check").fetchall():
        raise SystemExit("Błąd: niespójne klucze obce")


def main():
    WYNIK.parent.mkdir(parents=True, exist_ok=True)
    roboczy = WYNIK.with_suffix(".tmp")
    roboczy.unlink(missing_ok=True)
    db = sqlite3.connect(roboczy.as_uri(), isolation_level=None, uri=True)
    try:
        db.executescript(SCHEMAT.read_text(encoding="utf-8"))
        db.execute("PRAGMA foreign_keys = ON")
        # mode=ro: źródło zostaje nietknięte nawet przy błędzie w skrypcie.
        db.execute("ATTACH ? AS z", (ZRODLO.as_uri() + "?mode=ro",))
        db.execute("BEGIN")
        przenies_slownik(db)
        db.execute("COMMIT")
        sprawdz(db)
        db.execute("DETACH z")
        db.execute(f"PRAGMA user_version = {WERSJA}")
        db.execute("VACUUM")
    finally:
        db.close()
    os.replace(roboczy, WYNIK)
    print(f"Gotowe: {WYNIK.relative_to(PROJEKT)} ({WYNIK.stat().st_size // 1024} KB)")


if __name__ == "__main__":
    main()
