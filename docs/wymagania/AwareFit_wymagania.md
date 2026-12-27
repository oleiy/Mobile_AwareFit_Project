# AwareFit – wymagania funkcjonalne i niefunkcjonalne

Aplikacja **mobilna** na przedmiot *Programowanie Urządzeń Mobilnych*, pisana w **Kotlinie** (wymóg prowadzącego), z interfejsem w Jetpack Compose (Material Design 3) i bazą SQLite przez Room.
**Stan na 27.12.2026:** aplikacja jest gotowa. Numery wymagań się nie zmieniły, a treść jest zgodna z tym, co powstało. Czego nie ma, jest zaznaczone przy wymaganiu. Dokładny opis funkcji: [AwareFit_funkcjonalnosci.md](../AwareFit_funkcjonalnosci.md).
Bazą jest wcześniejszy projekt webowy „Dziennik treningowy AwareFit” (PHP + PostgreSQL + Chart.js), który przenosimy na urządzenia mobilne i rozwijamy.

---

## 1. Opis ogólny

AwareFit to „świadomy” dziennik treningowy. Nie jest tylko notesem do zapisywania serii. Aplikacja analizuje historię treningów i pomiarów ciała, a z surowych liczb robi wskazówki: tonaż, progres, balans partii mięśniowych, estymowane 1RM.

Użytkownik: osoba trenująca siłowo, która chce kontrolować progres.

**Zakres tej wersji:** moduł diety (kalorie, makroskładniki) został wyłączony z zakresu. Nowością względem wersji webowej są: kreator planu treningowego, trening wg planu, minutnik przerw, rekordy, własne ćwiczenia, notatki oraz edycja historii.

---

## 2. Wymagania funkcjonalne

### 2.1. Konto, tryb gościa i uwierzytelnianie

| ID | Wymaganie |
|----|-----------|
| FR-01 | Użytkownik może korzystać z aplikacji jako **gość**, bez logowania i rejestracji. |
| FR-02 | Użytkownik może założyć konto, podając nazwę użytkownika (unikalna) i hasło. E-mail (unikalny), imię, nazwisko, płeć i datę urodzenia może uzupełnić w profilu. |
| FR-03 | System waliduje format e-maila oraz unikalność nazwy użytkownika i e-maila. Błąd wskazuje, która wartość jest zajęta. |
| FR-04 | Hasła są przechowywane wyłącznie w postaci zahaszowanej. |
| FR-05 | Użytkownik loguje się nazwą użytkownika i hasłem. Przy błędnych danych widzi komunikat „Nieprawidłowa nazwa użytkownika lub hasło”. |
| FR-06 | Ekran logowania zawiera link do rejestracji. |
| FR-07 | Każdy zalogowany użytkownik widzi tylko własne dane. |
| FR-08 | Użytkownik może się wylogować (z panelu „Konto”). |
| FR-09 | Sesja logowania jest zapamiętywana na urządzeniu, jeśli użytkownik zostawi zaznaczone „Pozostań zalogowany”. Po ponownym otwarciu aplikacji nie trzeba wtedy logować się od nowa. |
| FR-10 | Aktywna sesja treningowa pozostaje aktywna, gdy użytkownik zminimalizuje lub zamknie aplikację (stoper i wprowadzone dane nie giną). Każda zmiana od razu trafia do bazy, a czas liczy się ze znaczników czasu. |
| FR-72 | **Konto jest lokalne.** Dane konta i wszystkie dane użytkownika są przechowywane wyłącznie na urządzeniu, w jednej lokalnej bazie. Aplikacja nie korzysta z serwera, a uwierzytelnianie odbywa się lokalnie. |
| FR-73 | Dane gościa są zapisywane lokalnie w tej samej bazie co dane kont, z oznaczeniem właściciela „gość” (kolumna `owner_user_id`). |
| FR-74 | Po rejestracji lub zalogowaniu aplikacja proponuje **przeniesienie danych gościa z tego urządzenia na konto** (treningi, plany, systemy treningowe, pomiary, własne ćwiczenia, aktywna sesja). Użytkownik może się zgodzić albo odłożyć to na później: dane gościa zostają nietknięte, a przenieść je można w panelu „Konto”. Jeśli konto ma już własne dane, dane gościa są do nich dopisywane. |
| FR-75 | Przeniesienie danych gościa na konto jest **atomowe** (w jednej transakcji): przenosi się całość albo nic. Dane słownika podstawowego (wspólne) nie są przenoszone. |
| FR-76 | Po wylogowaniu użytkownik wraca do trybu gościa z danymi gościa (jeśli nie zostały przeniesione). Dane konta pozostają na urządzeniu i są dostępne po ponownym zalogowaniu. |

### 2.2. Profil użytkownika

| ID | Wymaganie |
|----|-----------|
| FR-11 | Ekran profilu pokazuje: avatar, e-mail, imię i nazwisko, nazwę użytkownika, płeć (Mężczyzna / Kobieta), datę urodzenia. |
| FR-12 | Dla niezalogowanego użytkownika ekran profilu działa jak konto gościa (z możliwością przejścia do logowania lub rejestracji). |
| FR-13 | W nagłówku wyświetlane jest imię i nazwisko. Jeśli ich brak, wyświetlana jest nazwa użytkownika. |
| FR-14 | Użytkownik może edytować dane profilu. |
| FR-15 | Użytkownik może usunąć swoje konto. |

### 2.3. Pomiary ciała

Pomiary są opcjonalną funkcją, a nie warunkiem korzystania z aplikacji.

| ID | Wymaganie |
|----|-----------|
| FR-16 | Użytkownik może dodać własny pomiar: wzrost, waga, obwody (klatka, biceps, talia, pas, biodra, udo). Wszystkie pola są opcjonalne. Zapisanego pomiaru nie można zmienić ani usunąć. |
| FR-17 | Pomiary mają znacznik czasu i tworzą historię, którą użytkownik może przeglądać. |
| FR-18 | Aplikacja pokazuje ostatnie pomiary w kompaktowej siatce z datą ostatniej aktualizacji. |
| FR-19 | Przy braku pomiarów wyświetlany jest *empty state* zachęcający do pierwszego wpisu. |

### 2.4. Kreator planu treningowego

Plan treningowy to jeden dzień treningowy (np. „Push A”). Plany można łączyć w **systemy treningowe** (np. „Push Pull Legs”).

| ID | Wymaganie |
|----|-----------|
| FR-20 | Użytkownik może utworzyć **system treningowy** i nadać mu nazwę. |
| FR-21 | Plany można przypisać do systemu na dwa sposoby: najpierw utworzyć system i dodawać do niego plany, albo najpierw utworzyć plany i później przypisać je do systemu. Plan może też istnieć bez systemu. |
| FR-22 | Użytkownik tworzy plan przyciskiem **„Nowy plan dnia”**, który uruchamia kreator. |
| FR-23 | Na wstępie kreatora użytkownik wpisuje **tytuł** (nazwę planu) i wybiera **dni tygodnia**: żaden, jeden lub kilka. |
| FR-24 | Przycisk **„Dodaj ćwiczenie”** otwiera wybór ćwiczeń z **wyszukiwarką** oraz filtrami: najpierw **partia mięśniowa**, następnie **funkcja mięśnia**. |
| FR-25 | Po wybraniu ćwiczenia użytkownik może opcjonalnie przypisać **chwyt** (spośród chwytów dostępnych dla ćwiczenia). *Poza zakresem: chwyt pominięto.* |
| FR-26 | Do ćwiczenia w planie użytkownik przyciskiem **„Dodaj serię”** dodaje dowolną liczbę serii. |
| FR-27 | Dla ćwiczenia w planie użytkownik może ustawić: **zakres powtórzeń**, **wartość stopera** (czas przerwy) oraz **notatkę**. |
| FR-28 | Użytkownik dodaje kolejne ćwiczenia i zapisuje plan. |
| FR-29 | Użytkownik może edytować i usuwać plany i systemy, zmieniać kolejność ćwiczeń w planie oraz przenosić plany między systemami. |
| FR-30 | Każdy plan ma przycisk **„Rozpocznij”**, który od razu tworzy trening z ćwiczeniami, liczbą serii i ustawieniami z rozpiski (patrz 2.5). |

#### Analiza objętości planu (panel boczny)

Objętość liczona jest w **seriach na partię mięśniową**, z uwzględnieniem partii głównej i pomocniczych ćwiczenia.

| ID | Wymaganie |
|----|-----------|
| FR-31 | Każde ćwiczenie ma przypisaną **partię główną** oraz **partie pomocnicze**. Seria ćwiczenia liczy się jako **1 seria** dla partii głównej i **½ serii** dla każdej partii pomocniczej (np. wyciskanie hantli: klatka 1, triceps ½, barki ½). |
| FR-32 | W kreatorze dostępny jest **panel wysuwany z boku**, który pokazuje objętość na partię mięśniową dla **bieżącego planu (sesji)**, liczbowo i wizualnie (np. paski lub wykres). Aktualizuje się na bieżąco przy dodawaniu ćwiczeń i serii. |
| FR-33 | Dla **systemu treningowego** (np. Push Pull Legs) panel pokazuje to samo zestawienie w ujęciu **tygodniowym**, czyli suma objętości ze wszystkich planów systemu. |

Ustalono: waga partii pomocniczych (½) jest stała. W ujęciu tygodniowym plan liczy się tyle razy, ile ma dni, a plan bez dnia raz. Cel to 10–20 serii na partię tygodniowo, dla jednego dnia połowa. Plan bez systemu ma tylko widok dnia. Szablonów i kopiowania planów nie ma.

### 2.5. Sesja treningowa

| ID | Wymaganie |
|----|-----------|
| FR-34 | Użytkownik może **rozpocząć pusty trening**. |
| FR-35 | Użytkownik może **rozpocząć trening według planu**: wybiera plan (np. z systemu) i dotyka „Rozpocznij”. Do treningu trafiają ćwiczenia, liczba serii oraz ustawienia z rozpiski (zakres powtórzeń, notatka, wartość stopera jako domyślny czas przerwy). |
| FR-36 | Po rozpoczęciu sesji uruchamia się **licznik czasu trwania**. Użytkownik może go wstrzymać, wznowić i edytować. |
| FR-37 | W pustym treningu użytkownik dodaje ćwiczenia, wybierając je z podziałem na **partię mięśniową**, a także **funkcję mięśnia**. |
| FR-38 | Dla wybranego ćwiczenia użytkownik wpisuje kolejne serie: ciężar, liczba powtórzeń, RIR (numer serii nadawany automatycznie). Zależnie od ćwiczenia zamiast tego czas, dystans albo dodatkowy ciężar lub asysta. |
| FR-39 | Pola formularza podpowiadają (placeholder) ciężar, powtórzenia i RIR z ostatniego treningu tego ćwiczenia. |
| FR-40 | Użytkownik zatwierdza **każdą serię osobno**. |
| FR-41 | Po zatwierdzeniu serii rusza **minutnik przerwy** przy danym ćwiczeniu, ustawiony na wybrany czas. Po upływie czasu aplikacja sygnalizuje to **wibracją i dźwiękiem**, a w tle także powiadomieniem. |
| FR-42 | Użytkownik może **zmienić ćwiczenie z planu**. Może skorzystać z podpowiedzi systemu (ćwiczenia o tej samej funkcji mięśnia) albo wybrać dowolne inne ćwiczenie. |
| FR-43 | Użytkownik może dowolnie **zmieniać kolejność ćwiczeń** w trakcie sesji. |
| FR-44 | Użytkownik może dodać **notatkę do każdego ćwiczenia** w sesji. |
| FR-45 | Podsumowanie sesji przed zapisem pokazuje wszystkie ćwiczenia i serie. Użytkownik może je edytować lub usunąć przed finalizacją. |
| FR-46 | W podsumowaniu użytkownik może dodać **notatkę do całej sesji** (oraz nadać tytuł treningowi). |
| FR-47 | Zakończenie sesji zapisuje całość atomowo (trening → ćwiczenia → serie) i dodaje ją do historii. |
| FR-48 | Aktywna sesja jest utrzymywana lokalnie, więc zamknięcie aplikacji nie powoduje utraty danych (por. FR-10). |
| FR-49 | **Rekordy:** gdy w zatwierdzonej serii zostanie pobity rekord (**objętość**, **estymowane 1RM** lub **największy ciężar**), aplikacja wyświetla powiadomienie lub komunikat o rekordzie. |

### 2.6. Słownik ćwiczeń

| ID | Wymaganie |
|----|-----------|
| FR-50 | Każde ćwiczenie w słowniku ma: **nazwę**, **rysunki**, **instrukcję wykonania**. 15 z 326 ćwiczeń nie ma jeszcze rysunku. |
| FR-51 | Każde ćwiczenie ma tagi: **partia mięśniowa** (główna oraz pomocnicze) i **funkcja mięśnia**. Słownik można przeglądać, wyszukiwać i filtrować po tych tagach. *Wzorzec ruchowy jest tylko w bazie, a chwyt pominięto.* |
| FR-52 | Użytkownik może **utworzyć własne ćwiczenie**: nazwa, zdjęcie (opcjonalnie), opis/instrukcja, tagi, partia główna i pomocnicze. |
| FR-53 | Użytkownik może edytować i usuwać swoje ćwiczenia. Ćwiczenia ze słownika podstawowego są tylko do odczytu. |

### 2.7. Historia treningów

| ID | Wymaganie |
|----|-----------|
| FR-54 | Historia to **lista** od najnowszego, pogrupowana miesiącami. Wiersz pokazuje: tytuł, datę, partie, czas trwania, tonaż i liczbę rekordów. Listę można zawęzić do miesiąca albo zakresu dat. |
| FR-55 | Po rozwinięciu treningu użytkownik widzi **szczegóły** sesji: wszystkie serie (ciężar, powtórzenia, RIR), notatki do ćwiczeń i do sesji. |
| FR-56 | Tonaż sesji = Σ (ciężar × powtórzenia) po wszystkich seriach. Przy ćwiczeniach z masą ciała ciężar to masa ciała + dodatek − asysta. |
| FR-57 | Użytkownik może **edytować** zapisany trening (serie, ćwiczenia, notatki, tytuł, czas). |
| FR-58 | Użytkownik może **usunąć** zapisany trening. |

### 2.8. Start (dashboard)

| ID | Wymaganie |
|----|-----------|
| FR-59 | Start jest ekranem startowym. Pokazuje skrót: passa treningowa, liczba treningów w bieżącym tygodniu, plan na dziś, objętość tygodnia, waga i ostatnie rekordy. |
| FR-60 | Ze Startu można szybko rozpocząć trening (pusty lub wg planu). |

### 2.9. Panel progresu

| ID | Wymaganie |
|----|-----------|
| FR-61 | **Wykres objętości ogólnej** (np. tygodniowej) za wybrany okres wstecz. |
| FR-62 | **Kalendarz miesiąca** z zaznaczonymi dniami, w których odbył się trening, oraz informacją o **passie (streak)**. |

### 2.10. Nawigacja

| ID | Wymaganie |
|----|-----------|
| FR-63 | Główna nawigacja (dolny pasek): **Start, Trening, Progres, Historia**. |
| FR-64 | Progres ma własną zakładkę. Profil, pomiary, słownik ćwiczeń i ustawienia są w panelu „Konto”, który otwiera avatar. |

### 2.11. Funkcje opcjonalne (analizy i podpowiedzi)

Funkcje z wersji webowej spoza zakresu podstawowego. Powstały wszystkie oprócz FR-65 i FR-66.

| ID | Wymaganie |
|----|-----------|
| FR-65 | *Coach Advice*: status progresji ćwiczenia (nowe / progres / stagnacja / regresja) na podstawie dwóch ostatnich sesji, z rekomendacją zmiany obciążenia. *Poza zakresem.* |
| FR-66 | Automatyczne rozpoznawanie systemu treningowego (Full Body, Push Pull Legs, Upper/Lower itd.). *Poza zakresem.* |
| FR-67 | Trend objętości: porównanie ostatniego pełnego tygodnia z poprzednim w procentach. |
| FR-68 | Balans mięśniowy: udział partii w objętości z 7 dni i ostrzeżenie o pominiętych partiach. |
| FR-69 | Estymowane 1RM dla każdego ćwiczenia z ciężarem i powtórzeniami, z serii do 10 powtórzeń. |
| FR-70 | Wykres progresji wybranego ćwiczenia (1RM, ciężar, objętość). |
| FR-71 | Wykres zmian wagi i obwodów w czasie. |

---

## 3. Wymagania niefunkcjonalne

### 3.1. Technologia i środowisko

| ID | Wymaganie |
|----|-----------|
| NFR-01 | AwareFit jest aplikacją **mobilną napisaną w Kotlinie**. |
| NFR-02 | Android 8.0 lub nowszy, Jetpack Compose z Material Design 3, Room, Coil. Aplikacja nie korzysta z serwera, dane są przechowywane lokalnie w jednej bazie SQLite na urządzeniu (patrz FR-72). |

### 3.2. Wydajność i responsywność

| ID | Wymaganie |
|----|-----------|
| NFR-03 | Aplikacja działa płynnie podczas treningu. Dodawanie serii, zatwierdzanie i obsługa minutnika nie powodują zauważalnych opóźnień. |
| NFR-04 | Ekrany z danymi (Start, Historia, Progres) ładują się szybko. W trakcie ładowania nie pokazują stanu pustego. |

### 3.3. Niezawodność i bezpieczeństwo danych

| ID | Wymaganie |
|----|-----------|
| NFR-05 | Aktywna sesja treningowa (czas, ćwiczenia, serie, notatki) nie jest tracona po zminimalizowaniu aplikacji, jej zamknięciu ani restarcie urządzenia. |
| NFR-06 | Licznik czasu sesji i minutnik przerwy działają poprawnie także wtedy, gdy ekran jest wygaszony lub aplikacja działa w tle. Koniec przerwy jest sygnalizowany użytkownikowi. |
| NFR-07 | Zapis treningu jest spójny: albo zapisuje się w całości, albo wcale. |
| NFR-08 | Tryb gościa działa bez konta i bez internetu. |
| NFR-09 | Hasła użytkowników nie są przechowywane w postaci jawnej. Zalogowany użytkownik ma dostęp wyłącznie do własnych danych. Ponieważ konta są lokalne, logowanie służy rozdzieleniu profili na urządzeniu i nie chroni danych przed osobą mającą dostęp do pamięci telefonu. |
| NFR-10 | Aplikacja poprawnie obsługuje brak danych i błędy (puste listy, błędne dane wejściowe), nie przerywając pracy użytkownika. |
| NFR-19 | Dane są powiązane z jednym urządzeniem. Odinstalowanie aplikacji lub zmiana telefonu oznacza utratę danych i kont, bo eksportu i importu danych nie ma. Ograniczenie jest opisane w dokumentacji. |

### 3.4. Użyteczność i wygląd

| ID | Wymaganie |
|----|-----------|
| NFR-11 | Interfejs jest w języku polskim, w Material Design 3, z motywem **ciemnym** (domyślnym) i **jasnym** do wyboru oraz niebiesko-indygowymi akcentami. |
| NFR-12 | Obsługa jest wygodna na siłowni: jedna ręka, duże elementy dotykowe, szybkie wprowadzanie serii przy minimalnej liczbie dotknięć. |
| NFR-13 | Spójny wygląd i zachowanie komponentów na wszystkich ekranach, z czytelnymi komunikatami, pustymi stanami i potwierdzeniami akcji. |
| NFR-14 | Komunikat o pobitym rekordzie jest wyraźny, ale nie przerywa treningu. |
| NFR-15 | Podstawowa dostępność: czytelny kontrast, opisy elementów graficznych. |

### 3.5. Utrzymanie i rozwój

| ID | Wymaganie |
|----|-----------|
| NFR-16 | Kod jest modularny, z oddzieleniem interfejsu, logiki i danych, a projekt wersjonowany w Git. |
| NFR-17 | Aplikację można łatwo rozbudowywać (nowe ćwiczenia, tagi, analizy), bez zmian w istniejących funkcjach. |
| NFR-18 | Projekt ma dokumentację techniczną i instrukcję uruchomienia ([README.md](../../README.md)). |

---

## 4. Rozstrzygnięte pytania

| Pytanie | Decyzja |
|---|---|
| Co z danymi gościa po założeniu konta? | Przenoszone za zgodą użytkownika, w jednej transakcji (FR-73–FR-76) |
| Co, gdy konto ma już własne dane? | Dane gościa są dopisywane, nic nie jest nadpisywane. Gdy trening trwa i u gościa, i na koncie, przeniesienie czeka na zakończenie jednego z nich |
| Gdzie są dane zalogowanego użytkownika? | Lokalnie, w tej samej bazie; serwera nie ma (FR-72) |
| Czy pomiary można edytować i usuwać? | Nie, można tylko dodać nowy |
| Jaki wzór 1RM? | Wathen, dla serii do 10 powtórzeń |
| Co oznacza „rekord objętości”? | Najlepsza objętość jednej serii |
| Czy tagi mają stałe słowniki? | Tak: 16 mięśni w 14 partiach i ich funkcje. Chwyt pominięto |
| Waga partii pomocniczych? | Stała, ½ serii |
| Skąd obrazy ćwiczeń? | Rysunki z projektów Everkinetic i Workout Guide (CC BY-SA 4.0), dołączone do aplikacji, więc działają bez internetu |
| Gdzie w nawigacji progres, słownik i kreator? | Progres to zakładka, słownik jest w panelu „Konto”, a kreator w zakładce Trening |
| Czy będzie eksport i import danych? | Nie |

---

## 5. Model danych konta i gościa

- Jedna lokalna baza SQLite (Room). Treningi, plany, systemy, pomiary i własne ćwiczenia mają kolumnę `owner_user_id`.
- Gość to stały wiersz nr 1 w tabeli użytkowników. Ćwiczenia ze słownika podstawowego nie mają właściciela.
- Przeniesienie danych gościa to jedna transakcja, która zmienia właściciela we wszystkich powiązanych tabelach. Trwający trening przechodzi razem z resztą.
- Zapytania pokazują tylko dane bieżącego użytkownika (FR-07).

Pełny opis tabel: [projekt_bazy.md](../projekt_bazy.md).
