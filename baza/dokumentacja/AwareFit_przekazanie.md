# Słownik ćwiczeń: jak trafia do aplikacji

Stan na 27.12.2026.

## Z czego powstaje

| Plik | Zawartość |
|---|---|
| `baza/cwiczenia.csv`, `baza/warianty.csv` | ćwiczenia i warianty z tagami; tu wprowadza się poprawki |
| `baza/id.csv` | stałe numery ćwiczeń; nie edytować i nie usuwać |
| `baza/zrodlo/`, `baza/sylwetka/` | dane źródłowe Workout Guide i body-muscles |
| `baza/obrazy/assets/` | rysunki ćwiczeń i obrazki partii (SVG) |
| `baza/awarefit.db` | sam słownik, wynik skryptu `eksportuj.py` |

## Budowanie bazy aplikacji

W katalogu głównym projektu:

```powershell
python baza/buduj_baze_aplikacji.py
```

Skrypt łączy schemat z `docs/projekt_bazy.sql` ze słownikiem z `baza/awarefit.db` i zapisuje `android/app/src/main/assets/database/awarefit.db`: słownik oraz puste tabele użytkownika. Rysunki z `baza/obrazy/assets/` leżą w `android/app/src/main/assets/`.

`importuj.py` z opcją `--nadpisz` kasuje ręczne tagi, więc nie należy jej używać.

## Jak czyta go aplikacja

- Room kopiuje dołączoną bazę przy pierwszym uruchomieniu (`createFromAsset`), a rysunki SVG wyświetla Coil.
- Ścieżki w bazie zaczynają się od `assets/`, a w Androidzie to już folder główny: `"file:///android_asset/" + path.removePrefix("assets/")`.
- `exercise.instruction`: kroki oddzielone nową linią (numeruje aplikacja). `exercise.tip`: jedna wskazówka. Brak tekstu lub rysunku aplikacja pokazuje jako „brak”.
- `exercise_muscle.weight`: 1 główna partia, 0,5 drugorzędna.
- Sposoby zapisu: 1 ciężar i powtórzenia, 2 powtórzenia, 3 czas, 4 dystans i ciężar, 5 dodatkowy ciężar lub asysta i powtórzenia, 6 czas i ciężar, 7 dystans i czas.
- Objętość w trybie 5: (masa ciała + dodatek − asysta) × powtórzenia, z ostatniego pomiaru przed treningiem; bez pomiaru same powtórzenia.
- Cardio nie ma partii ani funkcji. Czas przerwy ustawia się w planie.
- Trzy części barku to na ekranach jedna partia „Barki” (`muscle_group`).
- Źródła i licencje z tabeli `attribution` są na ekranie „Źródła i licencje”.

## Zmiany po wydaniu

- `exercise.id` jest stałe. Ćwiczenia archiwizuje się (`is_archived`), a nie usuwa.
- Własne ćwiczenia mają `owner_user_id` i numery od 1 000 000.
- Baza jest jedna, więc nowy słownik musi trafić do zainstalowanej aplikacji migracją. Podmiana pliku skasowałaby dane użytkownika.

## Braki

- 15 ćwiczeń nie ma rysunku, a przy 2 chwyt na rysunku może się nie zgadzać.
- Na liście mięśni celowo nie ma zginaczy biodra i stożka rotatorów.
