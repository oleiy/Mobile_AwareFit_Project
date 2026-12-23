# AwareFit – plan wdrożenia aplikacji od nowa

**Zaakceptowany 23.12.2026** razem z rekomendacjami W-1–W-11.

Dokument obejmuje architekturę, nazewnictwo, bazę danych, reguły obliczeń i harmonogram. Zastępuje `model_danych.md` i `plan_rdzenia.md` (oba zostają w folderze bez zmian). Co aplikacja robi, mówi `../AwareFit_funkcjonalnosci.md`; jak budować ekrany, mówi `zasady_ui.md`.

## 1. Decyzje

Obowiązuje kolumna „Rekomendacja”.

| Nr | Sprawa | Rekomendacja | Dlaczego |
|---|---|---|---|
| **W-1** | Co ze starym kodem w `android/` | Przenieść do `_archiwum/android_proba/`, a nową aplikację założyć w pustym `android/` | Ścieżki i polecenia z dokumentów zostają aktualne, a stary kod jest pod ręką do porównania |
| **W-2** | Czy korzystać ze sprawdzonych fragmentów | Tak, ale tylko z konfiguracji Gradle i opisu tabel słownika. Ekrany, nawigacja i reszta powstają od zera | Te dwa elementy już działają z gotową bazą, a ich ponowne ustalanie nic nie daje |
| **W-3** | Punkt kontrolny rdzenia | Przesunąć z 30.12 na **1.01.2027** | Etapy zrobione 19–23.12 powstają jeszcze raz. Zostaje 5 dni na poziom 2 (rozdział 7) |
| **W-4** | Zapisywanie wersji w gicie | Pozwolić na **lokalne** commity po każdym zaakceptowanym etapie, bez wysyłania | Repozytorium nie ma ani jednego commita, więc dziś nie da się wrócić do działającej wersji |
| W-5 | Pierwsze wykonanie ćwiczenia | Nie jest rekordem, tylko punktem odniesienia | Inaczej w pierwszym treningu wszystko byłoby rekordem |
| W-6 | Barki w balansie | Seria liczy się raz, z największą wagą spośród trzech części barku | 15 ćwiczeń ma w bazie po kilka części barku. Sumowanie dałoby więcej niż 1 serię za jedną serię |
| W-7 | Cel serii na partię | 10–20 tygodniowo, 5–10 w planie dnia, dla każdej partii tak samo | Wartości z plansz I14 i I17; w bazie pola są puste |
| W-8 | ✓ przy pustych polach | Przyjmuje podpowiedź, jeśli jest jedną liczbą. Zakres („6–8”) trzeba zastąpić liczbą, więc kursor przechodzi do pola | Szybkie zatwierdzanie bez zapisywania wartości, której użytkownik nie widział |
| W-9 | Pomijanie ćwiczenia z zaliczonymi seriami | Zaliczone serie zostają i trafiają do historii | Wykonana praca nie znika |
| W-10 | Wstrzymanie stopera a przerwa | Przerwa odlicza dalej, ma własne wstrzymanie | To dwa osobne liczniki (M2 i M4) |
| W-11 | Bieżący tydzień w passie | Zwiększa passę, gdy jest w nim trening; dopóki trwa, brak treningu jej nie zeruje | Passa nie znika w poniedziałek rano |

Pytania o wygląd (Z-1–Z-4) są w `zasady_ui.md`, a P-1–P-6 w `audyt_md3/raport.md`. Dwa z nich dotyczą kont, więc trzeba je zamknąć przed etapem 10:

- **P-4:** F-04 wymaga przy rejestracji e-maila, imienia, nazwiska i płci, a plansza A4 ma tylko nazwę i hasło. Rekomendacja: zostawić A4, resztę uzupełniać w edycji profilu.
- **P-2:** „Usuń dane” na A9 nie ma opisu w F-08. Rekomendacja: usunąć z tego dialogu.

## 2. Architektura

### 2.1 Technologie

Bez zmian względem decyzji z 19.12: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, ViewModel, coroutines i Flow, Coil z `coil-svg`. `minSdk` 26, pakiet `pl.hedrzak.awarefit`, jeden moduł `app`, zależności łączone ręcznie (bez Hilt).

Jedna nowość: wtyczka **Kotlin Serialization**. Trasy nawigacji są wtedy klasami, a nie tekstami, więc literówka w trasie lub brak argumentu wychodzi przy kompilacji.

### 2.2 Warstwy

```
Ekran (Compose)  →  ViewModel  →  Repozytorium  →  DAO  →  Room
                        ↓               ↓
                    domain: modele i obliczenia (czysty Kotlin)
```

| Warstwa | Odpowiada za | Nie wolno |
|---|---|---|
| **Ekran** | Pokazuje `UiState`, przekazuje akcje | Liczyć, znać repozytorium ani bazę |
| **ViewModel** | Składa stan ekranu, obsługuje akcje | Znać DAO, trzymać `Context` |
| **Repozytorium** | Zapis i odczyt, transakcje, zamiana encji na modele | Zwracać encje do ekranów |
| **domain** | Modele, obliczenia, walidacja | Importować cokolwiek z `android.*` i `androidx.*` |
| **DAO** | Zapytania SQL | Zawierać reguły aplikacji |

Zależności idą tylko w dół. `domain` nie zależy od niczego, dlatego testujemy je bez emulatora.

### 2.3 Przepływ danych

1. DAO zwraca `Flow`, więc zmiana w bazie sama odświeża ekran.
2. ViewModel wystawia jeden `StateFlow<XxxUiState>`; ekran zbiera go przez `collectAsStateWithLifecycle()`.
3. Akcja użytkownika to wywołanie funkcji ViewModelu, np. `onSetConfirmed(setId)`.
4. Zdarzenia jednorazowe (snackbar, przejście po zapisie) są polem w `UiState`, które ekran potwierdza po obsłużeniu. Dzięki temu nie giną przy obrocie.

**Jedno źródło prawdy to baza.** Trwający trening nie żyje w pamięci ViewModelu: każda zmiana od razu trafia do bazy, a wpisywane wartości najpóźniej po 300 ms i przy opuszczeniu pola. Zamknięcie aplikacji niczego nie gubi (F-100).

**Aktualny użytkownik:** repozytoria same pobierają go z `UserRepository`. Ekran nigdy nie podaje numeru użytkownika, więc nie pokaże cudzych danych przez pomyłkę.

### 2.4 Struktura pakietów

```
pl.hedrzak.awarefit
├─ AwareFitApp.kt, AppContainer.kt, MainActivity.kt
├─ data
│  ├─ db            AppDatabase, Migrations, Converters
│  │  ├─ entity     po jednym pliku na grupę tabel
│  │  └─ dao
│  └─ repository    User, Exercise, Plan, Workout, Session, Measurement
├─ domain
│  ├─ model         modele używane przez ekrany
│  ├─ calc          objętość, 1RM, rekordy, balans, passa, czas planu
│  └─ validation    hasło, nazwa, pomiar, seria
├─ rest             alarm i powiadomienie końca przerwy
└─ ui
   ├─ theme         Theme, AwareColors
   ├─ component     AwareCard, SetTable, EmptyState, ConfirmDialog…
   ├─ format        liczby, daty i czas po polsku
   ├─ navigation    trasy, dolny pasek, baner sesji
   └─ start, training, plan, session, exercise, history, progress, account, settings
```

Każdy pakiet w `ui` ma ten sam układ: `XxxScreen.kt`, `XxxViewModel.kt`, `XxxUiState.kt`. Element trafia do `ui/component` dopiero wtedy, gdy używają go dwa ekrany; wyjątkiem jest `SetTable`, bo od początku wiadomo, że użyją go cztery.

### 2.5 Nawigacja

- Cztery zakładki (Start, Trening, Progres, Historia) w jednym `Scaffold` z dolnym paskiem i banerem sesji.
- Pozostałe widoki to ekrany nad zakładkami, bez dolnego paska.
- **Wybór ćwiczenia to jeden ekran z parametrem celu:** słownik, dodanie do sesji, do planu, zamiana. Zwraca numer ćwiczenia przez `SavedStateHandle` poprzedniego ekranu.
- Argumentem trasy jest zawsze numer (`Long`) albo cel (`enum`), nigdy cały obiekt.

### 2.6 Liczniki i koniec przerwy

Zapisujemy znaczniki czasu, a nie tykanie. Ekran odświeża tylko to, co widać.

- **Stoper:** `duration_seconds + (teraz − running_since)`; wstrzymany ma puste `running_since`.
- **Przerwa:** koniec w `rest_ends_at`; wstrzymana ma puste `rest_ends_at` i pozostałe sekundy w `rest_left_seconds`.
- **Sygnał przy zablokowanym telefonie:** `AlarmManager.setAlarmClock()`, a po nim powiadomienie z dźwiękiem i wibracją. `setExactAndAllowWhileIdle()` odpada, bo w trybie uśpienia działa najwyżej raz na 9 minut, a alarmy z `setAlarmClock` działają normalnie ([Doze](https://developer.android.com/training/monitoring-device-state/doze-standby)).
- **Uprawnienia:** `USE_EXACT_ALARM` (Android 13+) system przyznaje automatycznie, a `SCHEDULE_EXACT_ALARM` deklarujemy tylko dla Androida 12 ([alarmy](https://developer.android.com/develop/background-work/services/alarms)). Pierwsze podlega zasadom Google Play; nie sprawdzałem, czy minutnik przerwy je spełnia. Dotyczy to tylko publikacji w sklepie, której nie planujemy.
- **Powiadomienia:** o zgodę prosimy przy pierwszej przerwie, nie przy starcie aplikacji. Bez zgody zostaje sygnał w otwartej aplikacji.
- Do sprawdzenia w etapie 4: `setAlarmClock` może pokazywać ikonę budzika na pasku stanu.

### 2.7 Błędy

- Walidacja zwraca wynik (`sealed interface`), nie wyjątek.
- Zapis obejmujący kilka tabel zawsze w jednej transakcji.
- Nieoczekiwany błąd zapisu: snackbar „Nie udało się zapisać” i ponowienie. Danych na ekranie nie czyścimy.

## 3. Nazewnictwo

### 3.1 Zasady

- Kod i baza po angielsku; interfejs, komentarze i dokumentacja po polsku.
- Komentarz wyjaśnia, **dlaczego**, a nie co robi linia.

| Co | Wzór | Przykład |
|---|---|---|
| Tabela, kolumna | `snake_case`, liczba pojedyncza | `workout_set`, `rest_seconds` |
| Klucz obcy | `<tabela>_id`; właściciel zawsze `owner_user_id` | `plan_id` |
| Jednostka w nazwie | `_kg`, `_cm`, `_m`, `_seconds` | `distance_m` |
| Chwila | `_at` (milisekundy UTC) | `started_at` |
| Tak/nie | `is_…` | `is_done` |
| Encja Room | `XxxEntity` | `WorkoutSetEntity` |
| Model | bez dopisku | `WorkoutSet` |
| DAO, repozytorium | `XxxDao`, `XxxRepository` | `WorkoutDao` |
| Ekran, stan | `XxxScreen`, `XxxViewModel`, `XxxUiState` | `HistoryScreen` |
| Arkusz, okno | `XxxSheet`, `XxxDialog` | `RestTimerSheet` |
| Trasa | `XxxRoute` | `WorkoutEditRoute` |
| Odczyt na żywo / jednorazowy | `observeXxx()` / `getXxx()` | `observeHistory()` |
| Akcja z ekranu | `onXxx` | `onSetConfirmed` |
| Obliczenie | czasownik | `estimateOneRepMax()` |
| Tekst | `<ekran>_<element>` | `history_delete_title` |
| Test | zdanie po polsku w odwrotnych apostrofach | `` `seria ponad 10 powtórzeń nie ma 1RM` `` |

Jednostka w nazwie obowiązuje też w Kotlinie: `weightKg`, `restSeconds`. Samo `weight` albo `time` nie przechodzi.

### 3.2 Słowniczek

Jedno pojęcie ma jedną nazwę w interfejsie i jedną w kodzie.

| Interfejs | Kod | Uwaga |
|---|---|---|
| System treningowy | `TrainingSystem` | nigdy „grupa” ani `group` |
| Plan dnia | `Plan` | |
| Ćwiczenie w planie | `PlanExercise` | |
| Seria w planie | `PlanSet` | |
| Trening | `Workout` | trwający i zapisany |
| Trwający trening | `ActiveSession` | |
| Seria | `WorkoutSet` | |
| Tryb zapisu serii | `LogType` | nazwa z bazy |
| Partia (kafelek) | `MuscleGroup` | 14 partii: trzy części barku to jedna |
| Mięsień | `Muscle` | 16 wierszy w bazie |
| Funkcja | `MuscleFunction` | |
| Objętość | `volume` | |
| Szacowane 1RM | `oneRepMax` | |
| Rekord | `PersonalRecord` | |
| Passa | `streak` | |
| Przerwa | `rest` | |
| Pomiar ciała | `Measurement` | |
| Słownik ćwiczeń | `exercise` | nie `dictionary`: to ten sam ekran co wybór |

## 4. Baza danych

### 4.1 Zasady

- Jedna baza Room z gotowego pliku `awarefit.db` (wersja 1). Tabele użytkownika dochodzą migracją do wersji 2, słownik zostaje bez zmian.
- **Nie zapisujemy tego, co da się policzyć:** rekordów, objętości, 1RM, passy, balansu.
- Właściciela mają tabele nadrzędne; podrzędne znikają razem z rodzicem.
- Trening kopiuje z planu nazwy i cele, więc zmiana planu nie rusza historii.
- Kolejność to `position` od 0. Po zmianie numerujemy całą listę w jednej transakcji.
- Room nie opisuje w encjach warunków `CHECK`, więc zakresy wartości sprawdza `domain/validation`.

### 4.2 Co się zmienia względem modelu z 19.12

| Było | Jest | Dlaczego |
|---|---|---|
| `workout.status`, a jednego trwającego treningu pilnował tylko kod | Tabela `active_session` z kluczem `user_id` | Baza sama nie pozwala na drugi trwający trening |
| Jedno pole `rest_ends_at` | Cztery pola przerwy w `active_session` | M4 ma wstrzymanie, „01:12 / 02:00” i nazwę ćwiczenia; jedno pole tego nie zapisze |
| E-mail bez ograniczenia | Unikalny bez względu na wielkość liter | F-05 |
| `password_hash` i `password_salt` | Jedno pole z algorytmem, liczbą iteracji, solą i skrótem | Liczbę iteracji można później zmienić bez psucia starych haseł |
| `current_user_id` wymagany | Może być pusty | Po wylogowaniu i usunięciu konta pokazujemy A1 |
| `workout_exercise.rest_seconds` może być puste | Zawsze wypełnione przy starcie | Zmiana ustawień w trakcie treningu nie zmienia jego przerw |
| Nazwa systemu rozróżnia wielkość liter | Nie rozróżnia | „PPL” i „ppl” to dla użytkownika to samo |

### 4.3 Powiązania

```
app_state ── user ─┬─ user_settings (1:1)
                   ├─ measurement
                   ├─ exercise (własne) ── exercise_muscle
                   ├─ exercise_preference ── exercise
                   ├─ training_system ── plan ── plan_exercise ── plan_set
                   ├─ plan (bez systemu)
                   ├─ workout ── workout_exercise ── workout_set
                   └─ active_session (najwyżej 1) ── workout
```

### 4.4 Tabele

`?` = pole może być puste. Wszystkie `id` nadaje baza, bez ponownego użycia numerów.

**user**

| Pole | Uwagi |
|---|---|
| id, is_guest, created_at | gość to jeden zwykły wiersz |
| username? | 3–20 znaków: litery, cyfry, podkreślnik; unikalna |
| password_hash? | PBKDF2 z solą, nigdy samo hasło |
| email? | unikalny |
| first_name?, last_name?, gender? | |

**app_state** (jeden wiersz, id = 1): `current_user_id?`

**user_settings**: `user_id`, `weekly_goal` (1–7, domyślnie 3), `selected_system_id?` (puste = „Bez systemu”), `is_rest_signal_enabled`, `is_notifications_enabled`

**measurement**: `id, owner_user_id, measured_at, weight_kg?, height_cm?, chest_cm?, waist_cm?, biceps_cm?, thigh_cm?, hips_cm?, neck_cm?`. Przynajmniej jedna wartość. Bez edycji i usuwania.

**training_system**: `id, owner_user_id, name` (≤ 40, unikalna u właściciela)`, description?` (≤ 200)`, created_at`

**plan**: `id, owner_user_id, system_id?, name, weekday?` (1 = poniedziałek)`, position`

**plan_exercise**: `id, plan_id, exercise_id, position, rest_seconds?, note?` (≤ 500)

**plan_set**: `id, plan_exercise_id, position, reps_min?, reps_max?, rir?, duration_seconds?, distance_m?`

**workout**

| Pole | Uwagi |
|---|---|
| id, owner_user_id | |
| plan_id? | tylko do „Zapisz zmiany w planie”; usunięcie planu czyści pole |
| title? | kopia nazwy planu, ≤ 60; wymagany przy zapisie |
| system_name? | kopia |
| note? | ≤ 500 |
| started_at | |
| duration_seconds | w trakcie: czas naliczony do ostatniego wstrzymania |

**active_session**

| Pole | Uwagi |
|---|---|
| user_id | klucz, więc najwyżej jedna sesja na użytkownika |
| workout_id | unikalny |
| running_since? | puste = stoper wstrzymany |
| rest_exercise_id? | ćwiczenie, po którym trwa przerwa |
| rest_total_seconds? | „z 02:00”; puste = nie ma przerwy |
| rest_ends_at? | gdy odlicza |
| rest_left_seconds? | gdy wstrzymana |

Trening jest **zapisany**, gdy nie ma go w `active_session`. Ten warunek jest zapisany w kodzie raz, jako stała używana w zapytaniach.

**workout_exercise**: `id, workout_id, exercise_id, plan_exercise_id?, position, rest_seconds, note?, is_skipped`

- puste `plan_exercise_id`: dodane w trakcie (albo planu już nie ma),
- inne ćwiczenie niż w pozycji planu: zamienione.

**workout_set**

| Pole | Uwagi |
|---|---|
| id, workout_exercise_id, position, is_done | |
| weight_kg? | w trybie 5: dodatkowy ciężar |
| assist_kg? | tylko tryb 5; nigdy razem z `weight_kg` |
| reps?, duration_seconds?, distance_m?, rir? | |
| target_reps_min?, target_reps_max?, target_rir?, target_duration_seconds?, target_distance_m? | kopia celu z planu |

**exercise_preference**: `user_id, exercise_id, rest_seconds` (domyślna przerwa z M6)

**Indeksy:** każdy klucz obcy oraz pary `(owner_user_id, started_at)` w `workout` i `(owner_user_id, measured_at)` w `measurement`.

**Powiadomienia w aplikacji (F-17)** nie mają tabeli, bo nie ustalono, co zawierają. Dojdzie osobną migracją.

### 4.5 Operacje wymagające uwagi

Każda w jednej transakcji.

| Operacja | Przebieg |
|---|---|
| **Start z planu** | Utwórz trening i sesję, skopiuj ćwiczenia, serie i cele. Przerwa: plan → `exercise_preference` → 180 s |
| **Zapis treningu** (F-53) | Usuń niezatwierdzone serie i ćwiczenia bez serii, zapisz czas, usuń `active_session`. Gdy nie została żadna seria, nic nie zapisuj (komunikat) |
| **Zmiana przerwy w sesji** (M6, E5) | Zapisz w `workout_exercise` **i** w `exercise_preference`. Planu nie zmieniaj, więc następny trening z planu znowu weźmie wartość z planu |
| **Zamiana ćwiczenia** (N6) | Usuń zaliczone serie, wstaw nowe ćwiczenie. Przy tym samym trybie przejmij cele, przy innym tylko liczbę serii |
| **Własne ćwiczenie** | Numer od 1 000 000: największy użyty + 1. Usunięcie tylko archiwizuje |
| **Usunięcie konta** | Usuń użytkownika, potem jego własne ćwiczenia. Tabela `exercise` nie ma klucza obcego do użytkownika, więc baza nie zrobi tego sama |
| **Przeniesienie danych gościa** | Zmień właściciela systemów, planów, treningów, pomiarów i własnych ćwiczeń. Powtórzona nazwa systemu dostaje „(2)”. Domyślne przerwy konta mają pierwszeństwo. Gościowi wyczyść wybrany system |
| **Przeniesienie w trakcie treningu** | Sesja gościa przechodzi na konto. Gdy konto ma już własną, trening gościa zostaje u gościa, a jego powiązania z planem są czyszczone, żeby gość nie zmienił planu konta |

### 4.6 Co sprawdzono

Schemat utworzyłem na kopii `awarefit.db` w SQLite. Potwierdzone:

- baza odrzuca drugą trwającą sesję, powtórzony login, e-mail i nazwę systemu (także inną wielkością liter), a wiele kont bez e-maila przyjmuje;
- usunięcie systemu usuwa jego plany, a treningi zostają z nazwą systemu;
- nie da się usunąć ćwiczenia, które jest w historii;
- usunięcie konta nie zostawia żadnych jego danych, a słownik nadal ma 326 ćwiczeń;
- zapytanie o „Poprzednio” pomija trwający trening.

**Nie sprawdzono:** samego Room z nowymi encjami. To warunek ukończenia etapu 1. Operacji z 4.5 poza usunięciem konta też jeszcze nie próbowałem; dostają testy w swoich etapach. Bez względu na wielkość liter SQLite porównuje tylko litery bez polskich znaków, więc „Łydki” i „łydki” rozróżni; dla nazw systemów sprawdza to dodatkowo repozytorium.

## 5. Reguły obliczeń

Wszystkie w `domain/calc`, każda z testami. Liczą się tylko zatwierdzone serie.

### 5.1 Objętość i rekordy według trybu

| Tryb | Objętość w kg | Rekordy |
|---|---|---|
| 1 ciężar i powtórzenia | ciężar × powtórzenia | największy ciężar, 1RM, objętość serii |
| 2 powtórzenia | brak | powtórzenia |
| 3 czas | brak | czas |
| 4 dystans i ciężar | brak | ciężar, dystans |
| 5 dodatek lub asysta | (masa ciała + dodatek − asysta) × powtórzenia | dodatkowy ciężar; bez dodatku i asysty: powtórzenia |
| 6 czas i ciężar | brak | ciężar, czas |
| 7 dystans i czas | brak | dystans |

Tryby 4–7 w kolumnie „Rekordy” to propozycja: dotychczasowe ustalenia mówiły tylko „rekord czasu” i „rekord dystansu”. Masa ciała w trybie 5 pochodzi z ostatniego pomiaru z wagą przed treningiem; bez niego liczą się same powtórzenia.

### 5.2 Szacowane 1RM

Wzór Wathena: `100 × ciężar / (48,8 + 53,8 × e^(−0,075 × powtórzenia))`, tylko dla trybu 1 i 1–10 powtórzeń. Dla 1 powtórzenia wynikiem jest sam ciężar, bo wzór zawyża go o 1,3%. Sprawdzenie z planszą J14: 122,5 kg × 5 daje 142,8 kg, zgodnie.

### 5.3 Rekord

- Seria jest rekordem, gdy przebija **wszystkie wcześniejsze** wyniki użytkownika w tym ćwiczeniu, także z bieżącego treningu. Remis nie jest rekordem.
- W jednym treningu ćwiczenie ma najwyżej jeden rekord każdego typu (najlepszy). Tak liczą F5 i H1.
- Historia liczy rekordy chronologicznie, więc edycja starego treningu może zmienić późniejsze. L6 to zapowiada („przeliczymy objętość i rekordy”).

### 5.4 Pozostałe

- **Balans:** partia główna 1, drugorzędna ½; barki według W-6. „Cały system” sumuje plany systemu.
- **Czas planu:** serie × (60 s + przerwa), zaokrąglony do 5 minut.
- **Tydzień:** od poniedziałku, w strefie czasowej telefonu.
- **Godzina końca treningu** (F5): początek + czas trwania. Przy wstrzymaniach różni się od zegara.

## 6. Testy

| Rodzaj | Co | Kiedy |
|---|---|---|
| Jednostkowe (bez emulatora) | cały `domain`: obliczenia, walidacja, filtrowanie | razem z kodem |
| Bazy (emulator) | migracja 1 → 2, transakcje z 4.5 | etapy 1, 3, 5, 10 |
| Funkcjonalne | główna ścieżka: plan → trening → zapis → historia | etap 7, potem 15 |
| Ręczne | lista kontrolna z `zasady_ui.md`, rozdział 6 | każdy ekran |

Testy bazy działają na osobnej bazie, nie na danych aplikacji. Komputer ma mało pamięci, więc testy na emulatorze uruchamiamy pojedynczo, a po budowaniu zatrzymujemy Gradle.

## 7. Harmonogram

Etap kończy się działającą aplikacją i Twoją akceptacją na emulatorze. Dopiero wtedy zaczyna się następny. F-95–F-99 (motyw, statusy, cele dotykowe, stany puste, potwierdzenia) obowiązują w każdym.

### Rdzeń: do 1.01.2027

| Etap | Termin | Zakres | Gotowe, gdy |
|---|---|---|---|
| **1. Fundament** | 24–25.12 | F-02; projekt, baza, motyw z `zasady_ui.md`, nawigacja, gość | Room otwiera gotową bazę po migracji; test migracji przechodzi; cztery zakładki działają; gość powstaje raz |
| **2. Słownik** | 26.12 | F-34, F-35 (informacje), F-94; źródła i licencje | Wyszukiwanie i filtr po kilku partiach działają; braki opisane jako „brak” |
| **3. Serie i zapis** | 27–28.12 | F-33, F-36, F-38, F-39, F-41, F-42, F-51, F-52, F-53 | Da się zapisać trening w każdym używanym trybie; pustego nie; serie bez ✓ znikają |
| **4. Liczniki i ciągłość** | 29.12 | F-16, F-37, F-58, F-59, F-60, F-61, F-62, F-100 | Po zamknięciu aplikacji czas się zgadza; koniec przerwy słychać przy zablokowanym telefonie; bez zgody na powiadomienia aplikacja działa |
| **5. Systemy i plany** | 30–31.12 | F-19, F-20, F-21, F-22, F-23, F-24, F-25, F-26, F-27 (bez duplikowania), F-28, F-29, F-30, F-43, F-44, F-45, F-46, F-48 | Trening z planu ma jego serie, cele i przerwy; usunięcie planu nie zmienia historii |
| **6. Historia i Start** | 1.01 | F-09, F-13, F-14, F-15, F-68, F-69, F-71, F-73 | Trening widać w historii; usunięcie pyta; Start pokazuje plan na dziś albo jego brak |
| **7. Sprawdzenie rdzenia** | 1.01 | cała ścieżka | Test głównej ścieżki przechodzi |

W bazie nie ma ćwiczeń w trybie 6 (czas i ciężar). Tabela serii go obsłuży, ale sprawdzimy go dopiero przy własnych ćwiczeniach.

### Poziom 2: 2–6.01.2027

| Etap | Termin | Zakres |
|---|---|---|
| **8. Rekordy i balans** | 2.01 | F-54, F-55, F-56, F-57, F-82, F-32, F-83 |
| **9. Progres** | 3.01 | F-10, F-11, F-78, F-79, F-80, F-81, F-86 |
| **10. Konta i dane gościa** | 4.01 | F-01, F-03, F-04, F-05, F-06, F-07, F-08, F-18, F-87, F-88, F-89, F-90 |
| **11. Edycja zapisanych treningów** | 5.01 | F-72, F-74, F-75, F-76, F-77 |
| **12. Zamiana, pomijanie, notatki, kolejność** | 5–6.01 | F-31, F-40, F-47, F-49, F-50, F-63, F-64, F-65, F-66, F-67; „Zapisz zmiany w planie” |
| **13. Własne ćwiczenia, pomiary, Ustawienia** | 6.01 | F-12, F-91, F-92, F-93 |

### Na końcu

| Etap | Termin | Zakres |
|---|---|---|
| **14. Poziom 3** | tylko jeśli zostanie czas przed 7.01 | F-70, F-84, F-85, F-17, duplikowanie systemu (F-27), wykres z F-35 |
| **15. Poprawki i testy** | 7–10.01 | testy, dane przykładowe do pokazu, dokumentacja projektowa, próba prezentacji |
| **Oddanie** | **11.01** | |

### Ryzyko i co obcinamy

Poziom 2 to sześć etapów w pięć dni. Harmonogram nie ma zapasu, a terminy zależą też od tego, jak szybko będziesz sprawdzać etapy. Gdy zabraknie czasu:

1. Najpierw odpada cały poziom 3.
2. Potem skracamy poziom 2 od końca: etap 13, potem 12.
3. **Nie skracamy** etapów 1–7 ani dni 7–10.01. Działająca mniejsza aplikacja jest lepsza niż większa z błędami.

Jeśli rdzeń nie będzie gotowy do 2.01 wieczorem, ustalamy zakres poziomu 2 od nowa.

## 8. Jak pracujemy nad etapem

1. Czytam numery F-xx, plansze i zasady; wątpliwości zgłaszam **przed** kodem.
2. Kolejność: obliczenia z testami → baza i repozytorium → ViewModel → ekran.
3. Uruchamiam testy i sprawdzam ekran na emulatorze według listy kontrolnej.
4. Dostajesz krótkie podsumowanie: co działa, czego nie sprawdziłem, co kliknąć.
5. Po Twojej akceptacji zapisujemy wersję (jeśli W-4) i przechodzimy dalej.

Zmiana bazy, nazw ze słowniczka albo architektury w trakcie prac najpierw trafia do tego dokumentu, potem do kodu.
