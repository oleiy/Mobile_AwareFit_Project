# AwareFit: co przenieść do projektu aplikacji

## Pliki do aplikacji

| Stąd | Do projektu Android |
|---|---|
| `baza/awarefit.db` | `app/src/main/assets/database/awarefit.db` |
| zawartość `baza/obrazy/assets/` | `app/src/main/assets/` |

Ścieżki w bazie zaczynają się od `assets/`, a w Androidzie to już folder główny: `"file:///android_asset/" + path.removePrefix("assets/")`.

## Do repozytorium (poza `app/src`)

- Cały folder `baza/`: skrypty, `cwiczenia.csv`, `warianty.csv`, **`id.csv`**, `zrodlo/`, `sylwetka/`, `obrazy/`, `dokumentacja/`.
- `AwareFit_baza_cwiczen.md` (ustalenia; połóż obok folderu `baza/`).
- Twój plik `AwareFit_funkcjonalnosci.md` z wymaganiami.

Po przeniesieniu pracuj na jednej kopii bazy, żeby CSV się nie rozjechały. Pracę inżynierską można później rozszerzyć z tej kopii.

## Informacje dla projektu (np. do jego `CLAUDE.md`)

- Android, Kotlin, Android Studio, SQLite.
- SVG wyświetla Coil z dodatkiem `coil-svg`. Do bazy pasuje Room z `createFromAsset("database/awarefit.db")`; klasy muszą dokładnie odpowiadać tabelom.
- Kolor wyróżnionych partii: `#4D8BFF` (w logo i gradiencie `#00B9F0`).
- `exercise.instruction`: kroki oddzielone nową linią (numeruje aplikacja). `exercise.tip`: jedna wskazówka. Brak tekstu lub rysunku pokazuj jako „brak”.
- `exercise_muscle.weight`: 1 główna partia, 0,5 drugorzędna.
- Sposoby zapisu: 1 ciężar i powtórzenia, 2 powtórzenia, 3 czas, 4 dystans i ciężar, 5 dodatkowy ciężar lub asysta i powtórzenia, 6 czas i ciężar, 7 dystans i czas.
- Objętość w trybie 5: (masa ciała + dodatek − asysta) × powtórzenia, z ostatniego pomiaru przed treningiem; bez pomiaru same powtórzenia.
- Cardio nie ma partii ani funkcji. Czas przerwy ustawia się w planie.
- `exercise.id` jest stałe. Własne ćwiczenia mają `owner_user_id`; po wydaniu aplikacji ćwiczenia archiwizuj (`is_archived`), nie usuwaj.
- Aktualizacja słownika nie może nadpisać danych użytkownika. Zaplanuj to, zanim dodasz treningi (nowy `awarefit.db` zastępuje cały plik).
- Potrzebny ekran ze źródłami i licencjami (tabela `attribution`).

## Puste lub otwarte

- `muscle.target_sets_min` i `target_sets_max`.
- 15 ćwiczeń bez rysunku.
- Kolejność partii na ekranie (`muscle.sort_order` ma roboczą) i wspólny kafelek „Barki” do ustalenia przy widokach.
- Brak zginaczy biodra i stożka rotatorów na liście mięśni.
