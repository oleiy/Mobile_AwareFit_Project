# AwareFit – plan wdrożenia aplikacji od nowa

**Zaakceptowany 23.12.2026** razem z rekomendacjami W-1–W-11.

Dokument obejmuje architekturę, nazewnictwo, bazę danych, reguły obliczeń i harmonogram. Zastępuje `model_danych.md` i `plan_rdzenia.md` (oba w `../_archiwum/dokumenty/`). Co aplikacja robi, mówi `../AwareFit_funkcjonalnosci.md`; jak budować ekrany, mówi `zasady_ui.md`.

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
| W-8 | ✓ przy pustych polach | Przyjmuje podpowiedź, jeśli jest jedną liczbą. Przy powtórzeniach to wynik z poprzedniego treningu (25.12.2026); zakres („6–8”) widać tylko bez takiego wyniku i trzeba go zastąpić liczbą, więc kursor przechodzi do pola | Szybkie zatwierdzanie bez zapisywania wartości, której użytkownik nie widział |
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
│  ├─ db            AppDatabase, Converters
│  │  ├─ entity     po jednym pliku na grupę tabel
│  │  └─ dao
│  ├─ photo         zdjęcia profilowe i własnych ćwiczeń w plikach aplikacji
│  └─ repository    User, Exercise, Plan, Workout, Session, Measurement, Notification
├─ domain
│  ├─ model         modele używane przez ekrany
│  ├─ calc          objętość, 1RM, rekordy, balans, passa, czas planu
│  └─ validation    hasło, nazwa, pomiar, seria
├─ rest             alarm i powiadomienie końca przerwy
├─ reminder         przypomnienie o treningu w dniu planu
└─ ui
   ├─ theme         Theme, AwareColors
   ├─ component     AwareCard, SetTable, EmptyState, ConfirmDialog…
   ├─ format        liczby, daty i czas po polsku
   ├─ navigation    trasy, dolny pasek, baner sesji
   └─ start, training, plan, session, workout (edycja treningu i serii), exercise, history, progress, account, measurement, notification, settings
```

Każdy pakiet w `ui` ma ten sam układ: `XxxScreen.kt`, `XxxViewModel.kt`, `XxxUiState.kt`. Element trafia do `ui/component` dopiero wtedy, gdy używają go dwa ekrany; wyjątkiem jest `SetTable`, bo od początku wiadomo, że użyją go cztery.

### 2.5 Nawigacja

- Cztery zakładki (Start, Trening, Progres, Historia) w jednym `Scaffold` z dolnym paskiem i banerem sesji.
- Pozostałe widoki to ekrany nad zakładkami, bez dolnego paska.
- **Wybór ćwiczenia to jeden ekran z parametrem celu:** słownik, dodanie do sesji, do planu, do edytowanego treningu, zamiana. Zwraca numer ćwiczenia przez `SavedStateHandle` poprzedniego ekranu.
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

### 4.1 Model

Tabele, zasady i diagramy opisuje `projekt_bazy.md`, a dokładne pola `projekt_bazy.sql` (zaakceptowane 23.12.2026). Schemat w kodzie ma się z nimi zgadzać; zmiana bazy najpierw trafia do tych plików.

Gotowy plik bazy zawiera od razu cały schemat: słownik i puste tabele użytkownika. Od wersji 2 (25.12.2026) każda zmiana ma migrację w `AppDatabase.kt`, a `WERSJA` w `baza/buduj_baze_aplikacji.py` musi być taka sama jak w `AppDatabase`.

### 4.2 Operacje wymagające uwagi

Każda w jednej transakcji.

| Operacja | Przebieg |
|---|---|
| **Start z planu** | Utwórz trening i sesję, skopiuj nazwę planu i systemu, ćwiczenia, notatki, serie i cele. Przerwa: plan → `exercise_preference` → 180 s |
| **Zapis treningu** (F-53) | Usuń niezatwierdzone serie i ćwiczenia bez serii, zapisz czas, usuń `active_session`. Gdy nie została żadna seria, nic nie zapisuj (komunikat) |
| **Zmiana przerwy w sesji** (M6, E5) | Zapisz w `workout_exercise` **i** w `exercise_preference`. Planu nie zmieniaj, więc następny trening z planu znowu weźmie wartość z planu |
| **Zamiana ćwiczenia** (N6) | Usuń zaliczone serie, wstaw nowe ćwiczenie. Przy tym samym trybie przejmij cele, przy innym tylko liczbę serii |
| **Edycja planu** | Zmieniaj istniejące wiersze, nie twórz ich od nowa. Inaczej trwający trening straci powiązanie z planem |
| **Własne ćwiczenie** | Numer od 1 000 000: największy użyty + 1. Użyte tylko archiwizuj, nieużywane można skasować razem ze zdjęciem |
| **Usunięcie konta** | Jedno usunięcie użytkownika; resztę danych usuwa baza. Potem usuń pliki zdjęć |
| **Przeniesienie danych gościa** | Zmień właściciela systemów, planów, treningów, pomiarów, własnych ćwiczeń, powiadomień i trwającej sesji. Powtórzona nazwa systemu dostaje „(2)”. Domyślne przerwy konta mają pierwszeństwo. Gościowi wyczyść wybrany system |
| **Przeniesienie, gdy obie strony mają trwający trening** | Nic nie przenoś; komunikat, pytanie wróci przy następnym logowaniu |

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

- **Balans:** partia główna 1, drugorzędna ½; barki według W-6. „Cały system” sumuje plany systemu, każdy tyle razy, ile ma dni tygodnia (bez dnia: raz).
- **Czas planu:** serie × (60 s + przerwa), zaokrąglony do 5 minut.
- **Tydzień:** od poniedziałku, w strefie czasowej telefonu.
- **Godzina końca treningu** (F5): początek + czas trwania. Przy wstrzymaniach różni się od zegara.

## 6. Testy

| Rodzaj | Co | Kiedy |
|---|---|---|
| Jednostkowe (bez emulatora) | cały `domain`: obliczenia, walidacja, filtrowanie | razem z kodem |
| Bazy (emulator) | zgodność Room ze schematem, transakcje z 4.2 | etapy 1, 3, 5, 10 |
| Funkcjonalne | główna ścieżka: plan → trening → zapis → historia | etap 7, potem 15 |
| Ręczne | lista kontrolna z `zasady_ui.md`, rozdział 6 | każdy ekran |

Testy bazy działają na osobnej bazie, nie na danych aplikacji. Komputer ma mało pamięci, więc testy na emulatorze uruchamiamy pojedynczo, a po budowaniu zatrzymujemy Gradle.

## 7. Harmonogram

Zakres, plansze, korekty i stan każdego etapu są w `etapy.md`. Etap kończy się działającą aplikacją i Twoją akceptacją na emulatorze; dopiero wtedy zaczyna się następny.

| Termin | Etapy |
|---|---|
| 24–25.12 | 1. Fundament |
| 26.12 | 2. Słownik ćwiczeń |
| 27–28.12 | 3. Pusty trening: serie i zapis |
| 29.12 | 4. Liczniki i ciągłość treningu |
| 30–31.12 | 5a. Tworzenie systemów i planów, 5b. Zakładka Trening i trening z planu |
| 1.01 | 6. Historia i Start, 7. Sprawdzenie rdzenia |
| 2.01 | 8. Rekordy i balans |
| 3.01 | 9. Progres |
| 4.01 | 10. Konta i dane gościa |
| 5.01 | 11. Edycja zapisanych treningów |
| 5–6.01 | 12. Zamiana, pomijanie, notatki, kolejność |
| 6.01 | 13. Własne ćwiczenia, pomiary, Ustawienia |
| tylko jeśli zostanie czas przed 7.01 | 14. Poziom 3 |
| 7–10.01 | 15. Poprawki i testy |
| **11.01** | **Oddanie** |

W bazie nie ma ćwiczeń w trybie 6 (czas i ciężar). Tabela serii go obsłuży, ale sprawdzimy go dopiero przy własnych ćwiczeniach.

### Ryzyko i co obcinamy

Poziom 2 to sześć etapów w pięć dni. Harmonogram nie ma zapasu, a terminy zależą też od tego, jak szybko będziesz sprawdzać etapy. Gdy zabraknie czasu:

1. Najpierw odpada cały poziom 3.
2. Potem skracamy poziom 2 od końca: etap 13, potem 12.
3. **Nie skracamy** etapów 1–7 ani dni 7–10.01. Działająca mniejsza aplikacja jest lepsza niż większa z błędami.

Jeśli rdzeń nie będzie gotowy do 2.01 wieczorem, ustalamy zakres poziomu 2 od nowa.

## 8. Jak pracujemy nad etapem

Piszesz „kolejny etap”: to akceptacja poprzedniego (zapisuję go lokalnym commitem) i start następnego. Dokładna kolejność pracy i warunki ukończenia są w `../android/CLAUDE.md`.

Zmiana bazy, nazw ze słowniczka albo architektury w trakcie prac najpierw trafia do tego dokumentu, potem do kodu.
