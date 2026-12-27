"""Tworzy bazę SQLite dla AwareFit z plików cwiczenia.csv i warianty.csv.

Opis słownika: dokumentacja/AwareFit_przekazanie.md.
Uruchomienie: python eksportuj.py
Plik awarefit.db powstaje od nowa przy każdym uruchomieniu. Gdy w danych jest
błąd, skrypt wypisuje listę i zostawia poprzednią bazę bez zmian.

Numery ćwiczeń (exercise.id) są zapisane w id.csv i nigdy się nie zmieniają,
bo odwołują się do nich zapisane treningi. Nowe ćwiczenie dostaje kolejny numer,
usunięte zachowuje swój. Nie kasuj tego pliku i nie edytuj go ręcznie.
"""

import csv
import json
import sqlite3
import sys
from pathlib import Path

FOLDER = Path(__file__).resolve().parent
BAZA = FOLDER / "awarefit.db"
NUMERY = FOLDER / "id.csv"

SCHEMAT = """
CREATE TABLE attribution (
    id INTEGER PRIMARY KEY,
    author TEXT NOT NULL,
    license TEXT NOT NULL,
    license_url TEXT NOT NULL,
    source_url TEXT NOT NULL,
    changes TEXT
);
CREATE TABLE muscle (
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL,
    sort_order INTEGER NOT NULL,
    target_sets_min INTEGER,
    target_sets_max INTEGER,
    image_path TEXT,
    attribution_id INTEGER REFERENCES attribution(id)
);
CREATE TABLE movement (
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL
);
CREATE TABLE muscle_region (
    id INTEGER PRIMARY KEY,
    muscle_id INTEGER NOT NULL REFERENCES muscle(id),
    name_pl TEXT NOT NULL,
    UNIQUE (muscle_id, name_pl),
    UNIQUE (id, muscle_id)
);
CREATE TABLE muscle_function (
    id INTEGER PRIMARY KEY,
    muscle_id INTEGER NOT NULL REFERENCES muscle(id),
    movement_id INTEGER NOT NULL REFERENCES movement(id),
    in_awarefit INTEGER NOT NULL CHECK (in_awarefit IN (0, 1)),
    in_thesis INTEGER NOT NULL CHECK (in_thesis IN (0, 1)),
    UNIQUE (muscle_id, movement_id)
);
CREATE TABLE equipment (
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL
);
CREATE TABLE movement_pattern (
    id INTEGER PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL
);
CREATE TABLE log_type (
    id INTEGER PRIMARY KEY,
    name_pl TEXT NOT NULL,
    uses_weight INTEGER NOT NULL,
    uses_reps INTEGER NOT NULL,
    uses_time INTEGER NOT NULL,
    uses_distance INTEGER NOT NULL
);
CREATE TABLE exercise (
    id INTEGER PRIMARY KEY,
    source_id TEXT UNIQUE,
    name_pl TEXT NOT NULL,
    name_en TEXT,
    equipment_id INTEGER NOT NULL REFERENCES equipment(id),
    movement_pattern_id INTEGER NOT NULL REFERENCES movement_pattern(id),
    log_type_id INTEGER NOT NULL REFERENCES log_type(id),
    instruction TEXT,
    tip TEXT,
    owner_user_id INTEGER,
    is_archived INTEGER NOT NULL DEFAULT 0 CHECK (is_archived IN (0, 1)),
    base_exercise_id INTEGER REFERENCES exercise(id) DEFERRABLE INITIALLY DEFERRED,
    is_home INTEGER NOT NULL DEFAULT 0 CHECK (is_home IN (0, 1))
);
CREATE TABLE exercise_muscle (
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    muscle_id INTEGER NOT NULL REFERENCES muscle(id),
    weight REAL NOT NULL CHECK (weight IN (1, 0.5)),
    region_id INTEGER,
    PRIMARY KEY (exercise_id, muscle_id),
    FOREIGN KEY (region_id, muscle_id) REFERENCES muscle_region(id, muscle_id)
);
CREATE TABLE exercise_function (
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    muscle_function_id INTEGER NOT NULL REFERENCES muscle_function(id),
    is_primary INTEGER NOT NULL CHECK (is_primary IN (0, 1)),
    PRIMARY KEY (exercise_id, muscle_function_id)
);
CREATE TABLE exercise_image (
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    frame_no INTEGER NOT NULL,
    path TEXT NOT NULL,
    attribution_id INTEGER NOT NULL REFERENCES attribution(id),
    PRIMARY KEY (exercise_id, frame_no)
);
CREATE INDEX idx_exercise_muscle_muscle ON exercise_muscle(muscle_id);
CREATE INDEX idx_exercise_function_function ON exercise_function(muscle_function_id);
"""

# Kolejność partii: (kod, nazwa, funkcje liczone, funkcje tylko dodatkowe, regiony).
# Sekcje 1.3 i 6 pliku z ustaleniami.
PARTIE = [
    ("chest", "klatka",
     ["przywodzenie poziome ramienia", "zgięcie ramienia", "przywodzenie ramienia"],
     ["rotacja wewnętrzna ramienia"],
     ["górna", "mostkowo-żebrowa"]),
    ("lats", "najszerszy grzbietu",
     ["przywodzenie ramienia", "wyprost ramienia"],
     ["rotacja wewnętrzna ramienia"], []),
    ("trapezius", "czworoboczny",
     ["ściąganie łopatek", "unoszenie łopatek", "obniżanie łopatek"],
     ["rotacja łopatki w dół"],
     ["górny", "środkowy", "dolny"]),
    ("lower_back", "prostownik grzbietu",
     ["wyprost tułowia"], ["zgięcie boczne", "antywyprost"], []),
    ("front_delt", "bark przód",
     ["zgięcie ramienia"], ["przywodzenie poziome ramienia"], []),
    ("side_delt", "bark bok", ["odwodzenie ramienia"], [], []),
    ("rear_delt", "bark tył",
     ["odwodzenie poziome ramienia"],
     ["wyprost ramienia", "przywodzenie ramienia"], []),
    ("biceps", "biceps",
     ["zgięcie łokcia"],
     ["zgięcie ramienia", "supinacja przedramienia"], []),
    ("triceps", "triceps",
     ["wyprost łokcia"], ["wyprost ramienia"],
     ["głowa długa", "boczna i przyśrodkowa"]),
    ("forearms", "przedramię",
     ["chwyt", "zgięcie nadgarstka", "wyprost nadgarstka"], [], []),
    ("quads", "czworogłowy",
     ["wyprost kolana"], ["zgięcie biodra"], ["prosty uda", "obszerne"]),
    ("hamstrings", "tylna grupa uda",
     ["zgięcie kolana", "wyprost biodra"], [],
     ["głowy dwustawowe", "krótka głowa"]),
    ("glutes", "pośladki",
     ["wyprost biodra", "odwodzenie biodra"],
     ["rotacja zewnętrzna biodra"],
     ["wielki", "średni i mały"]),
    ("adductors", "przywodziciele",
     ["przywodzenie biodra"], ["wyprost biodra", "zgięcie biodra"], []),
    ("calves", "łydki",
     ["zgięcie podeszwowe"], ["zgięcie kolana"],
     ["brzuchaty", "płaszczkowaty"]),
    ("abs", "brzuch",
     ["zgięcie tułowia", "zgięcie boczne", "rotacja tułowia", "antywyprost",
      "antyzgięcie boczne", "antyrotacja"], [],
     ["prosty", "skośne"]),
]

SPRZET = {
    "sztanga": "barbell", "hantle": "dumbbell", "wyciąg": "cable",
    "maszyna": "machine", "maszyna Smitha": "smith_machine",
    "kettlebell": "kettlebell", "gumy": "band", "masa ciała": "bodyweight",
}

WZORCE = {
    "przysiad": "squat", "zawias biodrowy": "hip_hinge", "wykrok": "lunge",
    "wypychanie poziome": "horizontal_push", "wypychanie pionowe": "vertical_push",
    "przyciąganie poziome": "horizontal_pull", "przyciąganie pionowe": "vertical_pull",
    "noszenie": "carry", "core": "core", "izolacja": "isolation", "cardio": "cardio",
}

# id, nazwa, ciężar, powtórzenia, czas, dystans
TRYBY = [
    (1, "ciężar i powtórzenia", 1, 1, 0, 0),
    (2, "powtórzenia", 0, 1, 0, 0),
    (3, "czas", 0, 0, 1, 0),
    (4, "dystans i ciężar", 1, 0, 0, 1),
    (5, "dodatkowy ciężar lub asysta i powtórzenia", 1, 1, 0, 0),
    (6, "czas i ciężar", 1, 0, 1, 0),
    (7, "dystans i czas", 0, 0, 1, 1),
]

LICENCJA = "CC BY-SA 4.0"
LICENCJA_URL = "https://creativecommons.org/licenses/by-sa/4.0/"
WORKOUT_GUIDE = "https://github.com/bryllim/workout-guide"


def czytaj(nazwa):
    with (FOLDER / nazwa).open(encoding="utf-8-sig", newline="") as plik:
        return list(csv.DictReader(plik, delimiter=";"))


def lista(tekst, separator=","):
    return [x.strip() for x in tekst.split(separator) if x.strip()]


def wczytaj_cwiczenia():
    bazowe = [r for r in czytaj("cwiczenia.csv") if r["status"] != "usunięte"]
    for r in czytaj("warianty.csv"):
        if r["status"] != "usunięte":
            bazowe.append(r)
    return bazowe


def czytaj_numery():
    if not NUMERY.exists():
        return {}
    return {r["source_id"]: int(r["id"]) for r in czytaj(NUMERY.name)}


def zapisz_numery(numery):
    robocze = NUMERY.with_suffix(".tmp")
    with robocze.open("w", encoding="utf-8-sig", newline="") as plik:
        zapis = csv.writer(plik, delimiter=";", lineterminator="\n")
        zapis.writerow(["source_id", "id"])
        zapis.writerows(sorted(numery.items(), key=lambda x: x[1]))
    robocze.replace(NUMERY)


def slowniki(db):
    """Wypełnia słowniki i zwraca identyfikatory potrzebne przy ćwiczeniach."""
    ruchy, funkcje, regiony, partie = {}, {}, {}, {}

    def ruch(nazwa):
        if nazwa not in ruchy:
            kod = f"movement_{len(ruchy) + 1}"
            ruchy[nazwa] = db.execute(
                "INSERT INTO movement (code, name_pl) VALUES (?, ?)", (kod, nazwa)
            ).lastrowid
        return ruchy[nazwa]

    for nr, (kod, nazwa, liczone, dodatkowe, lista_regionow) in enumerate(PARTIE, 1):
        db.execute(
            "INSERT INTO muscle (id, code, name_pl, sort_order) VALUES (?, ?, ?, ?)",
            (nr, kod, nazwa, nr),
        )
        partie[nazwa] = nr
        for region in lista_regionow:
            regiony[nazwa, region] = db.execute(
                "INSERT INTO muscle_region (muscle_id, name_pl) VALUES (?, ?)",
                (nr, region),
            ).lastrowid
        for funkcja, liczona in [(f, 1) for f in liczone] + [(f, 0) for f in dodatkowe]:
            identyfikator = db.execute(
                "INSERT INTO muscle_function "
                "(muscle_id, movement_id, in_awarefit, in_thesis) VALUES (?, ?, ?, 1)",
                (nr, ruch(funkcja), liczona),
            ).lastrowid
            if liczona:
                funkcje[nazwa, funkcja] = identyfikator

    sprzet, wzorce = {}, {}
    for nazwa, kod in SPRZET.items():
        sprzet[nazwa] = db.execute(
            "INSERT INTO equipment (code, name_pl) VALUES (?, ?)", (kod, nazwa)
        ).lastrowid
    for nazwa, kod in WZORCE.items():
        wzorce[nazwa] = db.execute(
            "INSERT INTO movement_pattern (code, name_pl) VALUES (?, ?)", (kod, nazwa)
        ).lastrowid
    db.executemany("INSERT INTO log_type VALUES (?, ?, ?, ?, ?, ?)", TRYBY)
    return partie, funkcje, regiony, sprzet, wzorce


def obrazki_partii(db):
    """Obrazki z miesnie.py; ścieżki jak w rysunkach ćwiczeń (assets/...)."""
    autor = db.execute(
        "INSERT INTO attribution (author, license, license_url, source_url, changes) "
        "VALUES (?, ?, ?, ?, ?)",
        ("Ivan Vulović (body-muscles)", "Apache-2.0",
         "https://www.apache.org/licenses/LICENSE-2.0",
         "https://github.com/vulovix/body-muscles",
         "Ścieżki rozbite na części, zmienione kolory i przypisanie do partii."),
    ).lastrowid
    bledy = []
    for (kod,) in db.execute("SELECT code FROM muscle").fetchall():
        sciezka = f"assets/miesnie/{kod}.svg"
        if not (FOLDER / "obrazy" / sciezka).exists():
            bledy.append(f"brak obrazka partii: {sciezka} (uruchom miesnie.py)")
        db.execute(
            "UPDATE muscle SET image_path = ?, attribution_id = ? WHERE code = ?",
            (sciezka, autor, kod),
        )
    return bledy


def przypisz_partie(r, partie, funkcje, regiony):
    """Zwraca wiersze partii i funkcji jednego ćwiczenia oraz listę błędów."""
    bledy = []
    glowne = lista(r["partia_glowna"])
    drugorzedne = lista(r["partie_drugorzedne"])
    nazwy_funkcji = lista(r["funkcja"])
    nazwy_regionow = lista(r["region"])

    if r["wzorzec"] == "cardio":
        if glowne or drugorzedne or nazwy_funkcji:
            bledy.append("cardio z partią lub funkcją")
        return [], [], bledy

    if not 1 <= len(glowne) <= 2:
        bledy.append("potrzebna jedna partia główna (wyjątkowo dwie)")
    for partia in glowne + drugorzedne:
        if partia not in partie:
            bledy.append(f"nieznana partia: {partia}")
    if set(glowne) & set(drugorzedne) or len(set(drugorzedne)) != len(drugorzedne):
        bledy.append("ta sama partia wpisana dwa razy")
    if bledy:
        return [], [], bledy

    wiersze_funkcji = []
    for partia in glowne:
        pasujace = [f for f in nazwy_funkcji if (partia, f) in funkcje]
        if not pasujace:
            bledy.append(f"partia {partia} nie ma funkcji liczonej")
        wiersze_funkcji += [funkcje[partia, f] for f in pasujace]
    for f in nazwy_funkcji:
        if not any((partia, f) in funkcje for partia in glowne):
            bledy.append(f"funkcja spoza listy partii głównej: {f}")

    regiony_partii = {}
    for region in nazwy_regionow:
        pasujace = [p for p in glowne if (p, region) in regiony]
        if not pasujace:
            bledy.append(f"region spoza partii głównej: {region}")
        else:
            regiony_partii[pasujace[0]] = regiony[pasujace[0], region]

    wiersze_partii = [(partie[p], 1, regiony_partii.get(p)) for p in glowne]
    wiersze_partii += [(partie[p], 0.5, None) for p in drugorzedne]
    return wiersze_partii, wiersze_funkcji, bledy


def buduj(db, cwiczenia, numery):
    db.execute("PRAGMA foreign_keys = ON")
    db.executescript(SCHEMAT)
    partie, funkcje, regiony, sprzet, wzorce = slowniki(db)
    atrybucje, identyfikatory, bledy = {}, {}, []

    def atrybucja(autor, zrodlo, zmiany):
        klucz = (autor, zrodlo, zmiany)
        if klucz not in atrybucje:
            atrybucje[klucz] = db.execute(
                "INSERT INTO attribution "
                "(author, license, license_url, source_url, changes) "
                "VALUES (?, ?, ?, ?, ?)",
                (autor, LICENCJA, LICENCJA_URL, zrodlo, zmiany or None),
            ).lastrowid
        return atrybucje[klucz]

    for r in cwiczenia:
        nazwa = r["name_en"]
        if r["status"] != "otagowane":
            bledy.append(f"{nazwa}: status „{r['status']}”")
            continue
        wiersze_partii, wiersze_funkcji, blad = przypisz_partie(r, partie, funkcje, regiony)
        if not r["name_pl"]:
            blad.append("brak polskiej nazwy")
        if r["sprzet"] not in sprzet:
            blad.append(f"nieznany sprzęt: {r['sprzet']}")
        if r["wzorzec"] not in wzorce:
            blad.append(f"nieznany wzorzec: {r['wzorzec']}")
        if r["sposob_zapisu"] not in {str(t[0]) for t in TRYBY}:
            blad.append(f"nieznany sposób zapisu: {r['sposob_zapisu']}")
        if r["domowe"] not in ("", "tak"):
            blad.append(f"nieznana wartość „domowe”: {r['domowe']}")
        if r["source_id"] in identyfikatory:
            blad.append(f"powtórzone source_id: {r['source_id']}")
        if blad:
            bledy += [f"{nazwa}: {b}" for b in blad]
            continue

        if r["source_id"] not in numery:
            numery[r["source_id"]] = max(numery.values(), default=0) + 1
        nr = identyfikatory[r["source_id"]] = numery[r["source_id"]]
        db.execute(
            "INSERT INTO exercise (id, source_id, name_pl, name_en, equipment_id, "
            "movement_pattern_id, log_type_id, instruction, tip, is_home) "
            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
            (nr, r["source_id"], r["name_pl"], nazwa, sprzet[r["sprzet"]],
             wzorce[r["wzorzec"]], int(r["sposob_zapisu"]),
             "\n".join(lista(r["instrukcja"], "|")) or None,
             r["wskazowka"] or None, r["domowe"] == "tak"),
        )
        db.executemany(
            "INSERT INTO exercise_muscle VALUES (?, ?, ?, ?)",
            [(nr, *w) for w in wiersze_partii],
        )
        db.executemany(
            "INSERT INTO exercise_function VALUES (?, ?, 1)",
            [(nr, f) for f in wiersze_funkcji],
        )

        obrazy = lista(r["obrazy"], "|")
        if obrazy:
            if r["zrodlo_url"]:
                autor = atrybucja("Everkinetic; Bryl Lim (Workout Guide)",
                                  r["zrodlo_url"], r["zrodlo_zmiany"])
            else:
                autor = atrybucja("Bryl Lim (Workout Guide)", WORKOUT_GUIDE, "")
            db.executemany(
                "INSERT INTO exercise_image VALUES (?, ?, ?, ?)",
                [(nr, klatka, sciezka, autor) for klatka, sciezka in enumerate(obrazy, 1)],
            )

    for r in cwiczenia:
        baza = r.get("base_source_id")
        if not baza or r["source_id"] not in identyfikatory:
            continue
        if baza not in identyfikatory:
            bledy.append(f"{r['name_en']}: brak ćwiczenia bazowego {baza}")
            continue
        db.execute(
            "UPDATE exercise SET base_exercise_id = ? WHERE id = ?",
            (identyfikatory[baza], identyfikatory[r["source_id"]]),
        )
    return bledy + obrazki_partii(db)


def main():
    robocza = BAZA.with_suffix(".tmp")
    robocza.unlink(missing_ok=True)
    db = sqlite3.connect(robocza)
    try:
        numery = czytaj_numery()
        if len(set(numery.values())) != len(numery):
            sys.exit("id.csv: ten sam numer ma dwa ćwiczenia.")
        bledy = buduj(db, wczytaj_cwiczenia(), numery)
        if not bledy:
            db.execute("PRAGMA user_version = 1")
            db.commit()
            liczby = {
                t: db.execute(f"SELECT COUNT(*) FROM {t}").fetchone()[0]
                for t in ("exercise", "exercise_muscle", "exercise_function",
                          "exercise_image", "muscle", "muscle_function",
                          "muscle_region", "attribution")
            }
    finally:
        db.close()
    if bledy:
        robocza.unlink()
        sys.exit("Baza nie powstała. Błędy:\n" + "\n".join(bledy))
    zapisz_numery(numery)
    try:
        robocza.replace(BAZA)
    except PermissionError:
        robocza.unlink()
        sys.exit(f"Zamknij program, który ma otwarty plik {BAZA.name}, i uruchom ponownie.")
    print(f"Zapisano {BAZA.name}: " + json.dumps(liczby, ensure_ascii=False))


if __name__ == "__main__":
    main()
