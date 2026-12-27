"""Tworzy 16 obrazków partii (baza/obrazy/assets/miesnie/*.svg) z sylwetki body-muscles.

Źródło ścieżek: github.com/vulovix/body-muscles (Apache 2.0), pliki w sylwetka/.
Zmiany wobec źródła: ścieżki rozbite na kawałki, górny kawałek pleców podzielony na
najszerszy grzbietu i tył barku, własne kolory, jedna wyróżniona partia na obrazku
i własne przypisanie kawałków do partii (nazwy w źródle bywają błędne, np. sześciopak
leży pod nazwami mięśnia zębatego i skośnych).
Uruchomienie: python miesnie.py            (kolor domyślny)
              python miesnie.py "#4CAF50"  (kolor wyróżnienia z motywu aplikacji)
"""

import re
import shutil
import sys
from pathlib import Path

FOLDER = Path(__file__).resolve().parent
WYNIK = FOLDER / "obrazy" / "assets" / "miesnie"
SZARY, WYROZNIONY, OBRYS = "#4a4a4a", "#4D8BFF", "#111111"
RAMKI = {"front": "-1 -1 33.5 94.5", "back": "35.5 -1 34.1 94.6"}


def obie(*nazwy):
    """Te same kawałki po lewej i prawej stronie ciała."""
    return [n.replace("*", s) for n in nazwy for s in ("left", "right")]


# kod partii z bazy: (widok, kawałki "id.numer")
PARTIE = {
    "chest": ("front", obie("chest-upper-*.0", "chest-lower-*.0")),
    "lats": ("back", obie("lats-upper-*.0", "lats-mid-*.0", "lats-lower-*.0")),
    "trapezius": ("back", obie("traps-upper-*.0", "traps-mid-*.0", "traps-lower-*.0")),
    "lower_back": ("back", obie("lower-back-erectors-*.0", "lower-back-ql-*.0")),
    "front_delt": ("front", obie("shoulder-side-*.1")),
    "side_delt": ("front", obie("shoulder-side-*.0")),
    "rear_delt": ("back", obie("deltoid-rear-*.0", "deltoid-rear-*.1")),
    "biceps": ("front", obie("biceps-*.1")),
    "triceps": ("back", obie("triceps-long-*.0", "triceps-lateral-*.0")),
    "forearms": ("front", obie("forearm-*.0", "forearm-*.1")),
    "quads": ("front", obie("quads-*.0", "quads-*.2", "adductors-*.1")),
    "hamstrings": ("back", obie("hamstrings-medial-*.0", "hamstrings-lateral-*.0")),
    "glutes": ("back", obie("gluteus-medius-*.0", "gluteus-maximus-*.0")),
    "adductors": ("front", obie("hip-flexor-*.0", "hip-flexor-*.1")),
    "calves": ("back", obie("calves-gastroc-medial-*.0", "calves-gastroc-lateral-*.0",
                            "calves-soleus-*.0")),
    "abs": ("front", obie("serratus-anterior-*.0", "obliques-*.0", "obliques-*.1",
                          "abs-lower-*.0")),
}


def rozbij(d):
    """Dzieli ścieżkę na kawałki, z bezwzględnym punktem początkowym każdego."""
    kawalki, x0, y0 = [], 0.0, 0.0
    liczba = r"-?[\d.]+(?:e-?\d+)?"
    for czesc in re.findall(r"[Mm][^Mm]*", d):
        m = re.match(rf"([Mm])\s*({liczba})[ ,]*({liczba})\s*(.*)", czesc, re.S)
        polecenie, x, y, reszta = m.groups()
        x, y = float(x), float(y)
        if polecenie == "m":  # po zamkniętym kawałku: względem jego początku
            x, y = x + x0, y + y0
        x0, y0 = x, y
        reszta = reszta.strip()
        if reszta and reszta[0] in "-.0123456789":
            reszta = ("l " if polecenie == "m" else "L ") + reszta
        kawalki.append(f"M {x:.4f},{y:.4f} {reszta}")
    return kawalki


def czytaj(widok):
    tekst = (FOLDER / "sylwetka" / f"muscles.{widok}.ts").read_text(encoding="utf-8")
    wynik = {}
    for nazwa, d in re.findall(r'\bid:\s*"([^"]+)".*?\bpath:\s*"([^"]+)"', tekst, re.S):
        # tylko polecenia i liczby ścieżki SVG
        assert re.fullmatch(r"[MmLlHhVvCcSsQqTtAaZz0-9eE.,+\- ]+", d), d[:40]
        for nr, kawalek in enumerate(rozbij(d)):
            wynik[f"{nazwa}.{nr}"] = kawalek
    if widok == "back":
        podziel_gore_plecow(wynik)
    return wynik


def podziel_gore_plecow(kawalki):
    """W źródle jeden kawałek obejmuje tył barku i górę najszerszego. Granica biegnie od czubka barku
    do wcięcia nad ramieniem, więc najszerszy sięga aż do barku (decyzja autora z 27.12.2026)."""
    for strona in ("left", "right"):
        nazwa = f"lats-upper-{strona}.0"
        punkty = re.findall(r"-?[\d.]+,-?[\d.]+", kawalki[nazwa])
        assert len(punkty) == 7, nazwa
        bark, najszerszy = punkty[:5], [punkty[0], *punkty[4:]]
        for cel, czesc in ((nazwa, najszerszy), (f"deltoid-rear-{strona}.1", bark)):
            kawalki[cel] = f"M {' L '.join(czesc)} Z"


def svg(widok, wybrane, barwa):
    kawalki = czytaj(widok)
    tlo = [f'  <path fill="{SZARY}" d="{d}"/>' for d in kawalki.values()]
    kolor = [f'  <path fill="{barwa}" d="{kawalki[nazwa]}"/>' for nazwa in wybrane]
    return "\n".join(
        [f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{RAMKI[widok]}" '
         f'stroke="{OBRYS}" stroke-width="0.12">',
         *tlo, *kolor, "</svg>"]) + "\n"


def main():
    barwa = sys.argv[1] if len(sys.argv) > 1 else WYROZNIONY
    if not re.fullmatch(r"#[0-9a-fA-F]{6}", barwa):
        sys.exit("Kolor podaj jako #RRGGBB, np. #4CAF50.")
    WYNIK.mkdir(parents=True, exist_ok=True)
    for plik in ("LICENSE", "NOTICE"):  # wymóg licencji Apache 2.0
        shutil.copy(FOLDER / "sylwetka" / plik, WYNIK / plik)
    for kod, (widok, wybrane) in PARTIE.items():
        (WYNIK / f"{kod}.svg").write_text(svg(widok, wybrane, barwa), encoding="utf-8", newline="\n")
    print(f"Zapisano {len(PARTIE)} obrazków w {WYNIK.name}/, kolor {barwa}")


if __name__ == "__main__":
    main()
