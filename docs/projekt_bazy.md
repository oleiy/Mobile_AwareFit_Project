# AwareFit – projekt bazy danych

**Zaakceptowany 23.12.2026.** Obejmuje całą aplikację: F-01–F-100, własne ćwiczenia, Ustawienia, źródła i licencje. Dokładne pola, typy i ograniczenia są w [projekt_bazy.sql](projekt_bazy.sql).

Jedna baza SQLite, 28 tabel: 13 to słownik ćwiczeń, 15 to dane użytkownika.

## 1. Schemat

### Słownik ćwiczeń

```mermaid
erDiagram
    muscle_group ||--|{ muscle : "obejmuje"
    muscle ||--o{ muscle_region : "ma części"
    muscle ||--|{ muscle_function : "ma funkcje"
    movement ||--o{ muscle_function : "ruch"
    exercise ||--o{ exercise_muscle : "angażuje"
    muscle ||--o{ exercise_muscle : "1 lub 0,5"
    exercise ||--o{ exercise_function : "realizuje"
    muscle_function ||--o{ exercise_function : ""
    exercise ||--o{ exercise_image : "3 klatki"
    equipment ||--o{ exercise : "sprzęt"
    movement_pattern ||--o{ exercise : "wzorzec"
    log_type ||--o{ exercise : "tryb serii 1–7"
    attribution ||--o{ exercise_image : "licencja"
    attribution ||--o{ muscle_group : "licencja"
```

### Dane użytkownika

```mermaid
erDiagram
    user |o--o| app_state : "zalogowany"
    user ||--|| user_settings : ""
    user ||--o{ measurement : ""
    user ||--o{ notification : ""
    user ||--o{ exercise_preference : "domyślna przerwa"
    user |o--o{ exercise : "własne"
    user ||--o{ training_system : ""
    user ||--o{ plan : ""
    training_system |o--o{ plan : "lub bez systemu"
    plan ||--o{ plan_day : "dni tygodnia"
    plan ||--o{ plan_exercise : ""
    plan_exercise ||--o{ plan_set : ""
    user ||--o{ workout : ""
    workout ||--o{ workout_exercise : ""
    workout_exercise ||--o{ workout_set : ""
    user ||--o| active_session : "najwyżej 1"
    active_session |o--|| workout : "trwa"
    plan |o--o{ workout : "źródło"
    exercise ||--o{ plan_exercise : ""
    exercise ||--o{ workout_exercise : ""
```

## 2. Tabele

`?` = pole może być puste.

### Słownik

| Tabela | Co przechowuje |
|---|---|
| **muscle_group** (nowa) | 14 partii z kafelków: nazwa, góra/dół ciała, kolejność, cel serii, obrazek |
| muscle | 16 mięśni; trzy części barku należą do jednej partii „Barki” |
| muscle_region, movement, muscle_function | Części mięśni, ruchy i funkcje mięśni |
| equipment, movement_pattern, log_type | Sprzęt, wzorzec ruchu, tryb zapisu serii |
| **exercise** | 326 ćwiczeń wbudowanych i własne; własne mają właściciela, numer od 1 000 000 i `photo_path?`; `is_home` oznacza typowo domowe |
| exercise_muscle, exercise_function, exercise_image | Partie (1 lub 0,5), funkcje i rysunki ćwiczenia |
| attribution | Źródła i licencje |

### Użytkownik

| Tabela | Najważniejsze pola |
|---|---|
| **user** | `is_guest, username?, password_hash?, email?, first_name?, last_name?, gender?, birth_date?`. Gość to zawsze wiersz nr 1 |
| **app_state** | Jeden wiersz: `current_user_id?, is_login_remembered, theme` (`dark`, `light`, `system`; wspólny dla wszystkich kont) |
| **user_settings** | `weekly_goal` (1–7)`, selected_system_id?, is_rest_signal_enabled, is_notifications_enabled` (koniec przerwy)`, is_workout_reminder_enabled, workout_reminder_minutes` (od północy, domyślnie 720 = 12:00)`, available_plates` (talerze, które ma użytkownik, w kg po przecinku; domyślnie wszystkie)`, bar_kg` (0, 10, 15 albo 20; domyślnie 20) |
| **measurement** | `measured_at`, waga, wzrost i sześć obwodów (klatka, biceps, talia, pas, biodra, udo); wszystkie opcjonalne, ale co najmniej jedno wypełnione. `neck_cm` jest nieużywane od wersji 5 |
| **exercise_preference** | Domyślna przerwa użytkownika dla ćwiczenia |
| **notification** (nowa) | `type, title, body?, workout_id?, exercise_id?, created_at, read_at?`; `event_key` nie pozwala dodać tego samego zdarzenia dwa razy. W `title` jest nazwa treningu albo liczba, w `body` liczba rekordów; zdanie układa ekran |

### Systemy i plany

| Tabela | Najważniejsze pola |
|---|---|
| **training_system** | `name` (unikalna u użytkownika)`, description?` |
| **plan** | `system_id?` (puste = „Bez systemu”)`, name, position` |
| **plan_day** (nowa) | Dni tygodnia planu: żaden, jeden lub kilka |
| **plan_exercise** | `exercise_id, position, rest_seconds?, note?` |
| **plan_set** | `reps_min?, reps_max?, rir?, duration_seconds?, distance_m?` |

### Treningi

| Tabela | Najważniejsze pola |
|---|---|
| **workout** | `plan_id?, plan_name?, system_name?, title?, note?, started_at, duration_seconds` |
| **workout_exercise** | `exercise_id, plan_exercise_id?, planned_set_count?, position, rest_seconds, note?, is_skipped` |
| **workout_set** | `is_done, weight_kg?, assist_kg?, reps?, duration_seconds?, distance_m?, rir?` oraz kopia celu z planu (`target_…`) |
| **active_session** | Stoper i przerwa trwającego treningu. Klucz to użytkownik, więc baza nie przyjmie drugiego |

## 3. Zasady

1. **Niczego wyliczalnego nie zapisujemy.** Rekordy, objętość, 1RM, passa, balans i „Ostatnio używane” powstają z serii, więc po edycji treningu zawsze się zgadzają.
2. **Trening to kopia planu.** Nazwy, cele i przerwy są skopiowane, więc zmiana lub usunięcie planu nie rusza historii.
3. **Trening jest zapisany, gdy nie ma go w `active_session`.** Wszystko trafia do bazy na bieżąco, więc zamknięcie aplikacji niczego nie gubi.
4. **Każda dana ma właściciela** w tabeli nadrzędnej. Usunięcie konta to jedno polecenie; baza sama usuwa resztę. Pliki zdjęć usuwa aplikacja.
5. **Ćwiczenia z historii nie da się usunąć**, tylko zarchiwizować. Nieużywane własne można skasować.
6. **Tryb zapisu ćwiczenia jest stały od pierwszego użycia.** Inaczej stare serie straciłyby sens. Dotyczy to też słownika: zamiast zmiany trybu dodajemy nowe ćwiczenie i archiwizujemy stare.
7. **Baza pilnuje tylko reguł, które się nie zmienią** (np. dzień 1–7, jeden gość). Limity znaków i zakresy z ekranów sprawdza kod, bo zmiana ograniczenia w SQLite wymaga przebudowy tabeli.
8. **Aktualizacja słownika** dotyka tylko ćwiczeń o numerach poniżej 1 000 000, czyli nigdy danych użytkownika.

## 4. Co się zmienia względem zaakceptowanego planu

| Zmiana | Dlaczego |
|---|---|
| `plan_day` zamiast jednego pola z dniem | Twoja decyzja: plan może mieć kilka dni |
| `notification` | Twoja decyzja: lista pod dzwonkiem zapisana w bazie |
| `exercise.photo_path` | Twoja decyzja: zdjęcie własnego ćwiczenia. Tabela rysunków wymaga licencji, więc się nie nadaje |
| `exercise.is_home` | Decyzja z 24.12.2026: 94 ćwiczenia typowo domowe (pompki, ćwiczenia na podłodze, gumy) można ukryć w słowniku. Własne ćwiczenia mają 0 |
| `workout.plan_name` | Po usunięciu planu bez systemu Historia pokazałaby „Pusty trening” (H1) |
| `muscle_group` | Barki, nazwy kafelków, góra/dół ciała i cel serii byłyby inaczej zaszyte w kodzie |
| Klucz obcy właściciela w `exercise` | Własne ćwiczenia znikają razem z kontem bez dodatkowego kodu |
| Sprzęt i wzorzec „inny” | Własne ćwiczenie nie dostaje fałszywego wzorca |
| Wersja 2: `app_state.theme`, `user_settings.is_workout_reminder_enabled` i `workout_reminder_minutes` | Zgoda z 25.12.2026: jasny motyw i przypomnienie o treningu. Migracja tylko dopisuje pola, więc dane zostają |
| Wersja 3: `user.birth_date` | Prośba z 26.12.2026: data urodzenia w koncie, nieobowiązkowa. Migracja tylko dopisuje pole |
| Wersja 4: `user_settings.available_plates` i `bar_kg` | Zgoda z 26.12.2026: kalkulator talerzy pamięta, jakie talerze i gryf ma użytkownik. Migracja tylko dopisuje pola |
| Wersja 5: `measurement.narrow_waist_cm` | Zgoda z 27.12.2026: talia zamiast szyi. SQLite nie zmienia warunku `CHECK`, więc migracja tworzy tabelę od nowa i przepisuje pomiary; dawne wartości szyi zostają w `neck_cm`, aplikacja ich nie pokazuje |
| `app_state.is_login_remembered` | Pole „Pozostań zalogowany” z A2; zadziała bez względu na decyzję P-6 |
| Przeniesienie danych gościa czeka, gdy gość **i** konto mają trwający trening | Plan zostawiał ten trening u gościa. Mógłby wtedy używać ćwiczenia należącego do konta i zablokować jego usunięcie |
| Cały schemat w gotowym pliku bazy zamiast dopisywania tabel przy pierwszym uruchomieniu | Jeden plik SQL zamiast tekstów w kodzie. Nic nie jest jeszcze wydane, więc to ostatni tani moment |

## 5. Trudniejsze miejsca

| Sprawa | Jak działa |
|---|---|
| **To samo ćwiczenie dwa razy** | „Poprzednio” porównuje pierwsze wystąpienie z pierwszym, drugie z drugim |
| **Kilka planów na dziś** | Start pokazuje pierwszy według kolejności w systemie |
| **Balans tygodniowy** | Plan liczy się tyle razy, ile ma dni; bez dnia raz. Bark raz na serię |
| **Cel serii** | 10–20 tygodniowo na partię; dla jednego dnia połowa, czyli 5–10 |
| **„Zapisz zmiany w planie”** (E6) | Pusty `plan_exercise_id` = dodane; inne ćwiczenie niż w planie = zamienione |
| **Godzina końca** (F5) | Początek + czas trwania. Po wstrzymaniach różni się od zegara |
| **Własne cardio** | Rozpoznajemy po wzorcu „cardio”, tak jak w słowniku |
| **Android 8** | Ma stary SQLite, więc zapytania nie używają funkcji okna |

## 6. Pokrycie funkcji

| Funkcje | Tabele |
|---|---|
| F-01–F-08, F-18, F-87–F-90 (konta, gość) | user, app_state; przeniesienie zmienia właściciela w tabelach z danymi |
| F-09–F-16 (Start, baner) | workout, plan_day, user_settings, active_session |
| F-17 (dzwonek) | notification |
| F-19–F-32 (systemy, plany, balans) | training_system, plan, plan_day, plan_exercise, plan_set, muscle_group |
| F-33–F-53 (trening i zapis) | workout, workout_exercise, workout_set, active_session, słownik |
| F-54–F-57, F-82 (rekordy) | liczone z workout_set |
| F-58–F-62, F-100 (stoper, przerwa, wznowienie) | active_session, exercise_preference |
| F-63–F-67 (zamiana) | exercise_function, workout_exercise |
| F-68–F-77 (historia i edycja) | workout, workout_exercise, workout_set |
| F-78–F-86 (progres) | liczone z workout; user_settings, muscle_group |
| F-91–F-93 (pomiary) | measurement |
| F-94, źródła, własne ćwiczenia | słownik, attribution, exercise |
| F-95–F-99 (wygląd, potwierdzenia) | bez bazy |

**Celowo bez miejsca w bazie:** chwyt, rozpoznawanie systemu, Coach Advice, synchronizacja z serwerem, strefa czasowa treningu (godziny pokazujemy w strefie telefonu).

## 7. Co sprawdzono

Schemat z pliku SQL utworzyłem w SQLite razem z prawdziwym słownikiem i wykonałem 44 sprawdzenia; wszystkie przeszły. Obejmują start z planu, zapis, zamianę i pominięcie, „Poprzednio”, rekord ciężaru, balans, kopię systemu, przeniesienie gościa oraz usunięcie systemu i konta. Odczyt 14 400 serii z 600 treningów trwał na komputerze 16 ms.

**Nie sprawdzono:** czy Room przyjmie ten schemat i jak działa na telefonie z Androidem 8. To pierwszy krok wdrożenia.
