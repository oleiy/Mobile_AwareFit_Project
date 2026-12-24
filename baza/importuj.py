"""Import ćwiczeń z manifestu Workout Guide do pliku cwiczenia.csv.

Reguły przeliczeń: ../AwareFit_baza_cwiczen.md, sekcja 4.
Uruchomienie: python importuj.py  (z opcją --nadpisz, gdy CSV już istnieje)
"""

import csv
import json
import re
import sys
from pathlib import Path

FOLDER = Path(__file__).resolve().parent
MANIFEST = FOLDER / "zrodlo" / "manifest.json"
WYNIK = FOLDER / "cwiczenia.csv"

SPRZET = {
    "Barbell": "sztanga",
    "Dumbbell": "hantle",
    "Cable": "wyciąg",
    "Kettlebell": "kettlebell",
    "Machine": "maszyna",
    "Resistance Band": "gumy",
    "Plate": "sztanga",
    **dict.fromkeys(
        ["Bodyweight", "Pull-up Bar", "Wall", "Towel", "Doorway", "Box",
         "Bench", "Chair", "Stability Ball"],
        "masa ciała",
    ),
}

CARDIO_NA_MASZYNIE = {
    "Cycling", "Elliptical", "Stair Climber", "Rowing",
    "Treadmill Incline Walk", "Assault Bike", "SkiErg",
}

MIESNIE = {
    "Chest": "klatka",
    "Lats": "najszerszy grzbietu",
    "Upper Back": "czworoboczny",
    "Lower Back": "prostownik grzbietu",
    "Biceps": "biceps",
    "Triceps": "triceps",
    "Forearms": "przedramię",
    "Quads": "czworogłowy",
    "Hamstrings": "tylna grupa uda",
    "Glutes": "pośladki",
    "Adductors": "przywodziciele",
    "Calves": "łydki",
    "Core": "brzuch",
    "Rear Delts": "bark tył",
}

POMIJANE_DRUGORZEDNE = {"Cardio", "Grip", "Groin", "Mobility", "Forearms"}

# Partie, które mają tylko jedną liczoną funkcję: można ją wpisać od razu.
JEDYNA_FUNKCJA = {
    "prostownik grzbietu": "wyprost tułowia",
    "bark przód": "zgięcie ramienia",
    "bark bok": "odwodzenie ramienia",
    "bark tył": "odwodzenie poziome ramienia",
    "biceps": "zgięcie łokcia",
    "triceps": "wyprost łokcia",
    "czworogłowy": "wyprost kolana",
    "przywodziciele": "przywodzenie biodra",
    "łydki": "zgięcie podeszwowe",
}

KOLUMNY = [
    "source_id", "name_en", "name_pl", "sprzet", "sposob_zapisu", "wzorzec",
    "partia_glowna", "region", "funkcja", "partie_drugorzedne", "instrukcja",
    "wskazowka", "obrazy", "zrodlo_url", "zrodlo_zmiany", "src_equipment",
    "src_type", "src_primary", "src_secondary", "do_sprawdzenia", "status",
    "domowe",
]


def sprzet(c):
    nazwa = c["name"]
    if "Smith Machine" in nazwa:
        return "maszyna Smitha"
    if c["equipment"] == "Cardio":
        return "maszyna" if nazwa in CARDIO_NA_MASZYNIE else "masa ciała"
    return SPRZET[c["equipment"]]


def sposob_zapisu(c, nasz_sprzet):
    typ, nazwa = c["exerciseType"], c["name"]
    if typ == "weight_reps":
        return 5 if nasz_sprzet == "masa ciała" else 1
    if typ == "bodyweight_reps":
        podpor = re.search(r"Pull-up|Chin-up|\bDips?\b", nazwa) and "Plank" not in nazwa
        return 5 if podpor else 2
    if typ == "distance_duration":
        return 4 if "Farmer" in nazwa else 7
    return {"assisted_bodyweight": 5, "duration": 3}[typ]


def partia_glowna(c, uwagi):
    zrodlowa, nazwa = c["primaryMuscle"], c["name"]
    if zrodlowa in MIESNIE:
        return MIESNIE[zrodlowa]
    if zrodlowa == "Shoulders":
        uwagi.append("bark: przód, bok czy tył")
        if re.search(r"Lateral Raise|Upright Row", nazwa):
            return "bark bok"
        if re.search(r"Rear|Reverse|Face Pull", nazwa):
            return "bark tył"
        return "bark przód"
    if zrodlowa == "Back":
        uwagi.append("plecy: najszerszy czy czworoboczny")
        return "czworoboczny" if "Shrug" in nazwa else "najszerszy grzbietu"
    if zrodlowa == "Posterior Chain":
        return "pośladki"
    raise ValueError(f"Nieznany mięsień główny: {zrodlowa} ({nazwa})")


def partie_drugorzedne(c, glowna, uwagi):
    wynik = []
    if c["primaryMuscle"] == "Posterior Chain":
        wynik = ["tylna grupa uda", "prostownik grzbietu"]
    else:
        for m in c["secondaryMuscles"]:
            if m in POMIJANE_DRUGORZEDNE:
                continue
            if m == "Core":
                # Zasada tagowania: stabilizacja bez tagu.
                uwagi.append("brzuch pominięty jako stabilizator")
                continue
            if m == "Shoulders":
                uwagi.append("bark drugorzędny: który")
                ciagniecie = glowna in ("najszerszy grzbietu", "czworoboczny", "biceps")
                wynik.append("bark tył" if ciagniecie else "bark przód")
            elif m == "Back":
                uwagi.append("plecy drugorzędne: które")
                wynik.append("najszerszy grzbietu")
            elif m in MIESNIE:
                wynik.append(MIESNIE[m])
            else:
                uwagi.append(f"nieprzeliczone: {m}")
    wynik = [m for m in dict.fromkeys(wynik) if m != glowna]
    if len(wynik) > 3:
        uwagi.append("przycięto do 3: " + ", ".join(wynik[3:]))
    return wynik[:3]


def wiersz(c):
    uwagi = []
    cardio = c["equipment"] == "Cardio" or c["primaryMuscle"] == "Legs"
    nasz_sprzet = sprzet(c)
    glowna = "" if cardio else partia_glowna(c, uwagi)
    drugorzedne = [] if cardio else partie_drugorzedne(c, glowna, uwagi)
    zrodlo = c["attribution"].get("source", {})
    if c["equipment"] in ("Wall", "Towel", "Doorway", "Box", "Bench", "Chair",
                          "Stability Ball", "Plate"):
        uwagi.append("sprawdź sprzęt")
    return {
        "source_id": c["id"],
        "name_en": c["name"],
        "name_pl": "",
        "sprzet": nasz_sprzet,
        "sposob_zapisu": sposob_zapisu(c, nasz_sprzet),
        "wzorzec": "cardio" if cardio else "",
        "partia_glowna": glowna,
        "region": "",
        "funkcja": JEDYNA_FUNKCJA.get(glowna, ""),
        "partie_drugorzedne": ", ".join(drugorzedne),
        "instrukcja": "",
        "wskazowka": "",
        "obrazy": " | ".join(f["path"] for f in c["frames"]),
        "zrodlo_url": zrodlo.get("url", ""),
        "zrodlo_zmiany": zrodlo.get("changes", ""),
        "src_equipment": c["equipment"],
        "src_type": c["exerciseType"],
        "src_primary": c["primaryMuscle"],
        "src_secondary": ", ".join(c["secondaryMuscles"]),
        "do_sprawdzenia": "; ".join(dict.fromkeys(uwagi)),
        "status": "do tagowania",
        "domowe": "",
    }


def main():
    if WYNIK.exists() and "--nadpisz" not in sys.argv:
        sys.exit("cwiczenia.csv już istnieje. Użyj --nadpisz (stracisz ręczne poprawki).")
    cwiczenia = json.loads(MANIFEST.read_text(encoding="utf-8"))
    wiersze = [wiersz(c) for c in cwiczenia if not c["isStretch"]]
    # utf-8-sig i średnik: polski Excel otwiera taki plik poprawnie.
    with WYNIK.open("w", encoding="utf-8-sig", newline="") as plik:
        zapis = csv.DictWriter(plik, fieldnames=KOLUMNY, delimiter=";")
        zapis.writeheader()
        zapis.writerows(wiersze)
    print(f"Zapisano {len(wiersze)} ćwiczeń do {WYNIK.name}")


if __name__ == "__main__":
    main()
