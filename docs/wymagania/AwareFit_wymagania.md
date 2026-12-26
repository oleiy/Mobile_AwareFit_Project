# AwareFit – wymagania funkcjonalne i niefunkcjonalne

Aplikacja **mobilna** na przedmiot *Programowanie Urządzeń Mobilnych*, pisana w **Kotlinie** (wymóg prowadzącego). Pozostałe elementy stacku technologicznego nie są jeszcze ustalone.
Bazą jest wcześniejszy projekt webowy „Dziennik treningowy AwareFit\" (PHP + PostgreSQL + Chart.js), który przenosimy na urządzenia mobilne i rozwijamy.

---

## 1. Opis ogólny

AwareFit to „świadomy\" dziennik treningowy. Nie jest tylko notesem do zapisywania serii. Aplikacja analizuje historię treningów i pomiarów ciała, a z surowych liczb robi wskazówki: tonaż, progres, balans partii mięśniowych, estymowane 1RM.

Użytkownik: osoba trenująca siłowo, która chce kontrolować progres.

**Zakres tej wersji:** moduł diety (kalorie, makroskładniki) został wyłączony z zakresu. Nowością względem wersji webowej są: kreator planu treningowego, trening wg planu, minutnik przerw, rekordy, własne ćwiczenia, notatki oraz edycja historii.

---

## 2. Wymagania funkcjonalne

### 2.1. Konto, tryb gościa i uwierzytelnianie

| ID | Wymaganie |
|----|-----------|
| FR-01 | Użytkownik może korzystać z aplikacji jako **gość**, bez logowania i rejestracji. |
| FR-02 | Użytkownik może założyć konto, podając: nazwę użytkownika (unikalna), e-mail (unikalny), hasło, imię, nazwisko, płeć. |
| FR-03 | System waliduje format e-maila oraz unikalność nazwy użytkownika i e-maila. Błąd wskazuje, która wartość jest zajęta. |
| FR-04 | Hasła są przechowywane wyłącznie w postaci zahaszowanej. |
| FR-05 | Użytkownik loguje się nazwą użytkownika i hasłem. Przy błędnych danych widzi komunikat „Nieprawidłowy login lub hasło\". |
| FR-06 | Ekran logowania zawiera link do rejestracji. |
| FR-07 | Każdy zalogowany użytkownik widzi tylko własne dane. |
| FR-08 | Użytkownik może się wylogować (z ekranu profilu). |
| FR-09 | Sesja logowania jest zapamiętywana na urządzeniu, więc po ponownym otwarciu aplikacji nie trzeba logować się od nowa. |
| FR-10 | Aktywna sesja treningowa pozostaje aktywna, gdy użytkownik zminimalizuje lub zamknie aplikację (stoper i wprowadzone dane nie giną). Mechanizm do ustalenia na etapie projektowania. |
| FR-72 | **Konto jest lokalne.** Dane konta i wszystkie dane użytkownika są przechowywane wyłącznie na urządzeniu, w jednej lokalnej bazie. Aplikacja nie korzysta z serwera, a uwierzytelnianie odbywa się lokalnie. |
| FR-73 | Dane gościa są zapisywane lokalnie w tej samej bazie co dane kont, z oznaczeniem właściciela „gość\" (np. kolumna `ownerId`). |
| FR-74 | Po rejestracji lub zalogowaniu aplikacja proponuje **przeniesienie danych gościa z tego urządzenia na konto** (treningi, plany, grupy planów, pomiary, własne ćwiczenia, aktywna sesja). Użytkownik może się zgodzić albo odmówić. Odmowa pozostawia dane gościa nietknięte. |
| FR-75 | Przeniesienie danych gościa na konto jest **atomowe** (w jednej transakcji): przenosi się całość albo nic. Dane słownika podstawowego (wspólne) nie są przenoszone. |
| FR-76 | Po wylogowaniu użytkownik wraca do trybu gościa z danymi gościa (jeśli nie zostały przeniesione). Dane konta pozostają na urządzeniu i są dostępne po ponownym zalogowaniu. |

### 2.2. Profil użytkownika

| ID | Wymaganie |
|----|-----------|
| FR-11 | Ekran profilu pokazuje: avatar, e-mail, imię i nazwisko, nazwę użytkownika, płeć (Mężczyzna / Kobieta). |
| FR-12 | Dla niezalogowanego użytkownika ekran profilu działa jak konto gościa (z możliwością przejścia do logowania lub rejestracji). |
| FR-13 | W nagłówku wyświetlane jest imię i nazwisko. Jeśli ich brak, wyświetlana jest nazwa użytkownika. |
| FR-14 | Użytkownik może edytować dane profilu. |
| FR-15 | Użytkownik może usunąć swoje konto. |

### 2.3. Pomiary ciała

Pomiary są opcjonalną funkcją, a nie warunkiem korzystania z aplikacji.

| ID | Wymaganie |
|----|-----------|
| FR-16 | Użytkownik może dodać własny pomiar: wzrost, waga, obwody (klatka, pas, biceps, udo, biodra, szyja). Wszystkie pola są opcjonalne. |
| FR-17 | Pomiary mają znacznik czasu i tworzą historię, którą użytkownik może przeglądać. |
| FR-18 | Aplikacja pokazuje ostatnie pomiary w kompaktowej siatce z datą ostatniej aktualizacji. |
| FR-19 | Przy braku pomiarów wyświetlany jest *empty state* zachęcający do pierwszego wpisu. |

### 2.4. Kreator planu treningowego

Plan treningowy to jeden dzień treningowy (np. „Push A\"). Plany można łączyć w **grupy** (np. „Push Pull Legs\").

| ID | Wymaganie |
|----|-----------|
| FR-20 | Użytkownik może utworzyć **grupę planów** i nadać jej nazwę. |
| FR-21 | Plany można przypisać do grupy na dwa sposoby: najpierw utworzyć grupę i dodawać do niej plany, albo najpierw utworzyć plany i później wrzucić je do grupy. Plan może też istnieć poza grupą. |
| FR-22 | Użytkownik tworzy plan przyciskiem **„Utwórz plan treningowy\"**, który uruchamia kreator. |
| FR-23 | Na wstępie kreatora użytkownik wpisuje **tytuł** (nazwę planu) i **wstępny dzień tygodnia**. |
| FR-24 | Przycisk **„Dodaj ćwiczenie\"** otwiera wybór ćwiczeń z **wyszukiwarką** oraz filtrami: najpierw **partia mięśniowa**, następnie **wzorzec ruchowy / funkcja mięśnia**. |
| FR-25 | Po wybraniu ćwiczenia użytkownik może opcjonalnie przypisać **chwyt** (spośród chwytów dostępnych dla ćwiczenia). |
| FR-26 | Do ćwiczenia w planie użytkownik przyciskiem **„Dodaj serię\"** dodaje dowolną liczbę serii. |
| FR-27 | Dla ćwiczenia w planie użytkownik może ustawić: **zakres powtórzeń**, **wartość stopera** (czas przerwy) oraz **notatkę**. |
| FR-28 | Użytkownik dodaje kolejne ćwiczenia i zapisuje plan. |
| FR-29 | Użytkownik może edytować i usuwać plany i grupy, zmieniać kolejność ćwiczeń w planie oraz przenosić plany między grupami. |
| FR-30 | Każdy plan ma przycisk **„Rozpocznij plan\"**, który od razu tworzy trening z ćwiczeniami, liczbą serii i ustawieniami z rozpiski (patrz 2.5). |

#### Analiza objętości planu (panel boczny)

Objętość liczona jest w **seriach na partię mięśniową**, z uwzględnieniem partii głównej i pomocniczych ćwiczenia.

| ID | Wymaganie |
|----|-----------|
| FR-31 | Każde ćwiczenie ma przypisaną **partię główną** oraz **partie pomocnicze**. Seria ćwiczenia liczy się jako **1 seria** dla partii głównej i **½ serii** dla każdej partii pomocniczej (np. wyciskanie hantli: klatka 1, triceps ½, barki ½). |
| FR-32 | W kreatorze dostępny jest **panel wysuwany z boku**, który pokazuje objętość na partię mięśniową dla **bieżącego planu (sesji)**, liczbowo i wizualnie (np. paski lub wykres). Aktualizuje się na bieżąco przy dodawaniu ćwiczeń i serii. |
| FR-33 | Dla **grupy planów** (np. PUSH PULL LEGS) panel pokazuje to samo zestawienie w ujęciu **tygodniowym**, czyli suma objętości ze wszystkich planów grupy. |

Do ustalenia: czy waga partii pomocniczych (½) jest stała czy edytowalna, jak liczyć tydzień, gdy plan ma kilka dni lub gdy go nie ma w grupie, czy wyświetlać zalecane zakresy serii na partię, szablony i kopiowanie planów, aktywny plan.

### 2.5. Sesja treningowa

| ID | Wymaganie |
|----|-----------|
| FR-34 | Użytkownik może **rozpocząć pusty trening**. |
| FR-35 | Użytkownik może **rozpocząć trening według planu**: wybiera plan (np. z grupy) i dotyka „Rozpocznij plan\". Do treningu trafiają ćwiczenia, liczba serii oraz ustawienia z rozpiski (zakres powtórzeń, notatka, wartość stopera jako domyślny czas przerwy). |
| FR-36 | Po rozpoczęciu sesji uruchamia się **licznik czasu trwania**. Użytkownik może go wstrzymać, wznowić i edytować. |
| FR-37 | W pustym treningu użytkownik dodaje ćwiczenia, wybierając je z podziałem na **partię mięśniową**, a także **funkcję mięśnia** lub **wzorzec ruchowy**. |
| FR-38 | Dla wybranego ćwiczenia użytkownik wpisuje kolejne serie: ciężar, liczba powtórzeń, RIR (numer serii nadawany automatycznie). |
| FR-39 | Pola formularza podpowiadają (placeholder) ciężar, powtórzenia i RIR z ostatniego treningu tego ćwiczenia. |
| FR-40 | Użytkownik zatwierdza **każdą serię osobno**. |
| FR-41 | Po zatwierdzeniu serii użytkownik może uruchomić **minutnik przerwy** przy danym ćwiczeniu, ustawiony na wybrany czas. Po upływie czasu aplikacja sygnalizuje to **wibracją lub dźwiękiem**. |
| FR-42 | Użytkownik może **zmienić ćwiczenie z planu**. Może skorzystać z podpowiedzi systemu (ćwiczenia o tym samym wzorcu ruchowym lub funkcji) albo wybrać dowolne inne ćwiczenie. |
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
| FR-50 | Każde ćwiczenie w słowniku ma: **nazwę**, **zdjęcie**, **instrukcję wykonania**. |
| FR-51 | Każde ćwiczenie ma tagi: **partia mięśniowa** (główna oraz pomocnicze), **funkcja mięśnia**, **wzorzec ruchowy** i **chwyt**. Słownik można przeglądać, wyszukiwać i filtrować po tych tagach. |
| FR-52 | Użytkownik może **utworzyć własne ćwiczenie**: nazwa, zdjęcie (opcjonalnie), opis/instrukcja, tagi, partia główna i pomocnicze. |
| FR-53 | Użytkownik może edytować i usuwać swoje ćwiczenia. Ćwiczenia ze słownika podstawowego są tylko do odczytu. |

### 2.7. Historia treningów

| ID | Wymaganie |
|----|-----------|
| FR-54 | Historia to lista **kafelków**, od najnowszego. Kafelek pokazuje: tytuł, datę, czas trwania, tonaż, ćwiczenia i liczbę serii dla każdego ćwiczenia. |
| FR-55 | Po wejściu w kafelek użytkownik widzi **szczegóły** sesji: wszystkie serie (ciężar, powtórzenia, RIR), notatki do ćwiczeń i do sesji. |
| FR-56 | Tonaż sesji = Σ (ciężar × powtórzenia) po wszystkich seriach. |
| FR-57 | Użytkownik może **edytować** zapisany trening (serie, ćwiczenia, notatki, tytuł, czas). |
| FR-58 | Użytkownik może **usunąć** zapisany trening. |

### 2.8. Dashboard

*[DO OMÓWIENIA] Wstępnie, po wycięciu diety:*

| ID | Wymaganie |
|----|-----------|
| FR-59 | Dashboard jest ekranem startowym. Pokazuje skrót: passa treningowa, liczba treningów w bieżącym tygodniu, ostatni trening. |
| FR-60 | Z dashboardu można szybko rozpocząć trening (pusty lub wg planu). |

### 2.9. Panel progresu

| ID | Wymaganie |
|----|-----------|
| FR-61 | **Wykres objętości ogólnej** (np. tygodniowej) za wybrany okres wstecz. |
| FR-62 | **Kalendarz miesiąca** z zaznaczonymi dniami, w których odbył się trening, oraz informacją o **passie (streak)**. |

### 2.10. Nawigacja

| ID | Wymaganie |
|----|-----------|
| FR-63 | Główna nawigacja (dolny pasek): **Dashboard, Trening, Historia, Profil**. |
| FR-64 | Panel progresu i słownik ćwiczeń są dostępne z poziomu aplikacji (miejsce w nawigacji do ustalenia). |

### 2.11. Funkcje opcjonalne (analizy i podpowiedzi)

Funkcje z wersji webowej, które na razie nie wchodzą do zakresu podstawowego. Do dodania, jeśli starczy czasu.

| ID | Wymaganie |
|----|-----------|
| FR-65 | *Coach Advice*: status progresji ćwiczenia (nowe / progres / stagnacja / regresja) na podstawie dwóch ostatnich sesji, z rekomendacją zmiany obciążenia. |
| FR-66 | Automatyczne rozpoznawanie systemu treningowego (Full Body, Push Pull Legs, Upper/Lower itd.). |
| FR-67 | Trend objętości: porównanie bieżącego tygodnia z poprzednim w procentach. |
| FR-68 | Balans mięśniowy: udział partii w objętości z 7 dni i ostrzeżenie o pominiętych partiach. |
| FR-69 | Estymowane 1RM dla bojów (wyciskanie, przysiad, martwy ciąg). |
| FR-70 | Wykres progresji objętości wybranego ćwiczenia. |
| FR-71 | Wykres zmian wagi i obwodów w czasie. |

---

## 3. Wymagania niefunkcjonalne

*Wersja otwarta. Wymagania są sformułowane ogólnie, bo stack i platforma docelowa nie są jeszcze w pełni ustalone. Zostaną doprecyzowane po tych decyzjach.*

### 3.1. Technologia i środowisko

| ID | Wymaganie |
|----|-----------|
| NFR-01 | AwareFit jest aplikacją **mobilną napisaną w Kotlinie**. |
| NFR-02 | Pozostałe elementy stacku (biblioteki itp.) zostaną ustalone w dalszych etapach. Wymagania funkcjonalne nie mogą od nich zależeć. Ustalone: aplikacja nie korzysta z serwera, dane są przechowywane lokalnie w jednej bazie SQLite na urządzeniu (patrz FR-72). |

### 3.2. Wydajność i responsywność

| ID | Wymaganie |
|----|-----------|
| NFR-03 | Aplikacja działa płynnie podczas treningu. Dodawanie serii, zatwierdzanie i obsługa minutnika nie powodują zauważalnych opóźnień. |
| NFR-04 | Ekrany z danymi (dashboard, historia, progres) ładują się szybko i informują użytkownika o ładowaniu. |

### 3.3. Niezawodność i bezpieczeństwo danych

| ID | Wymaganie |
|----|-----------|
| NFR-05 | Aktywna sesja treningowa (czas, ćwiczenia, serie, notatki) nie jest tracona po zminimalizowaniu aplikacji, jej zamknięciu ani restarcie urządzenia. |
| NFR-06 | Licznik czasu sesji i minutnik przerwy działają poprawnie także wtedy, gdy ekran jest wygaszony lub aplikacja działa w tle. Koniec przerwy jest sygnalizowany użytkownikowi. |
| NFR-07 | Zapis treningu jest spójny: albo zapisuje się w całości, albo wcale. |
| NFR-08 | Tryb gościa działa bez konta i bez internetu. |
| NFR-09 | Hasła użytkowników nie są przechowywane w postaci jawnej. Zalogowany użytkownik ma dostęp wyłącznie do własnych danych. Ponieważ konta są lokalne, logowanie służy rozdzieleniu profili na urządzeniu i nie chroni danych przed osobą mającą dostęp do pamięci telefonu. |
| NFR-10 | Aplikacja poprawnie obsługuje brak danych i błędy (puste listy, błędne dane wejściowe), nie przerywając pracy użytkownika. |
| NFR-19 | Dane są powiązane z jednym urządzeniem. Odinstalowanie aplikacji lub zmiana telefonu oznacza utratę danych i kont, o ile użytkownik nie zrobił kopii (np. opcjonalny eksport i import do pliku). Ograniczenie jest opisane w dokumentacji. |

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
| NFR-18 | Projekt ma dokumentację techniczną i instrukcję uruchomienia. |

---

## 4. Kwestie otwarte

1. ~~Co się dzieje z danymi gościa po założeniu konta?~~ **Rozstrzygnięte:** dane gościa są przenoszone na konto za zgodą użytkownika, atomowo (FR-73 – FR-76).
2. ~~Czy dane zalogowanego użytkownika są też przechowywane lokalnie?~~ **Rozstrzygnięte:** bez serwera, wszystko lokalnie w jednej bazie (FR-72).
3. Czy pomiary ciała można edytować i usuwać (w wersji webowej były niezmienne)?
4. Jaki wzór 1RM stosujemy do rekordów (w wersji webowej: Wathen)?
5. Co dokładnie oznacza „rekord objętości\": objętość serii, ćwiczenia czy całej sesji?
6. Czy tagi „funkcja mięśnia\", „wzorzec ruchowy\" i „chwyt\" mają stałe słowniki wartości?
7. Czy chwyt jest zapisywany także w sesji i historii, czy tylko w planie?
8. Waga partii pomocniczych (½): stała czy edytowalna? Czy liczymy też „zasięg\" pośredni (np. ¼)?
9. Skąd zdjęcia do ćwiczeń (własne, licencjonowane) i czy aplikacja działa z nimi offline?
10. Miejsce w nawigacji dla panelu progresu, słownika ćwiczeń i kreatora planu.
11. Treść dashboardu.
12. Co z przeniesieniem danych gościa, gdy konto ma już własne dane? Wstępnie: zwykłe scalenie (dane gościa dopisują się do konta), bez nadpisywania.
13. Czy dodajemy opcjonalny eksport i import danych do pliku (JSON) jako zamiennik synchronizacji między urządzeniami?

---

## 5. Notatki

**Decyzja dotycząca modelu danych (konto i gość):**
- Jedna lokalna baza SQLite (Room). Tabele z danymi użytkownika (treningi, plany, grupy planów, pomiary, własne ćwiczenia) mają kolumnę `ownerId`.
- Gość ma stałego właściciela (np. `"guest"`), zalogowany użytkownik swoje `userId`. Słownik ćwiczeń podstawowych jest wspólny (bez właściciela).
- Przeniesienie gościa na konto to jedna transakcja (`withTransaction`) przepisująca `ownerId` we wszystkich powiązanych tabelach jednocześnie.
- Wszystkie zapytania filtrują dane po `ownerId` bieżącego użytkownika (FR-07).
- Aktywną sesję treningową przenosimy razem z resztą danych albo kończymy przed przeniesieniem.
- Jeśli w przyszłości pojawi się serwer, trzeba będzie dodać UUID-y jako klucze główne i flagę synchronizacji. Obecny model `ownerId` zostaje bez zmian.

*(miejsce na kolejne pomysły)*
