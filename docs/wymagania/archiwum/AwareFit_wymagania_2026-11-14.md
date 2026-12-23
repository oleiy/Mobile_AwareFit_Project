# AwareFit – wymagania funkcjonalne i niefunkcjonalne

Aplikacja **mobilna** na przedmiot *Programowanie Urządzeń Mobilnych*, pisana w **Kotlinie** (wymóg prowadzącego). Pozostałe elementy stacku technologicznego nie są jeszcze ustalone.
Bazą jest wcześniejszy projekt webowy „Dziennik treningowy AwareFit" (PHP + PostgreSQL + Chart.js), który przenosimy na urządzenia mobilne i rozwijamy.

---

## 1. Opis ogólny

AwareFit to „świadomy" dziennik treningowy. Nie jest tylko notesem do zapisywania serii. Aplikacja analizuje historię treningów i pomiarów ciała, a z surowych liczb robi wskazówki: tonaż, progres, balans partii mięśniowych, estymowane 1RM.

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
| FR-05 | Użytkownik loguje się nazwą użytkownika i hasłem. Przy błędnych danych widzi komunikat „Nieprawidłowy login lub hasło". |
| FR-06 | Ekran logowania zawiera link do rejestracji. |
| FR-07 | Każdy zalogowany użytkownik widzi tylko własne dane. |
| FR-08 | Użytkownik może się wylogować (z ekranu profilu). |
| FR-09 | Sesja logowania jest zapamiętywana na urządzeniu, więc po ponownym otwarciu aplikacji nie trzeba logować się od nowa. |
| FR-10 | Aktywna sesja treningowa pozostaje aktywna, gdy użytkownik zminimalizuje lub zamknie aplikację (stoper i wprowadzone dane nie giną). Mechanizm do ustalenia na etapie projektowania. |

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

*Rozdział do osobnego rozpisania. Poniżej tylko to, co jest już ustalone.*

| ID | Wymaganie |
|----|-----------|
| FR-20 | Użytkownik może utworzyć plan treningowy podzielony na **dni treningowe** (np. Push / Pull / Legs). |
| FR-21 | Do każdego dnia planu użytkownik dodaje ćwiczenia ze słownika (w tym własne) i dla każdego ustala **liczbę serii**. |
| FR-22 | Użytkownik może edytować i usuwać plany oraz dni. |
| FR-23 | Każdy dzień planu ma przycisk **„Rozpocznij plan"**, który od razu tworzy trening z ćwiczeniami i liczbą serii z rozpiski (patrz 2.5). |

Do ustalenia: liczba planów, aktywny plan, nazwy dni, powtórzenia i RIR w rozpisce, kolejność dni, kopiowanie planów, gotowe szablony.

### 2.5. Sesja treningowa

| ID | Wymaganie |
|----|-----------|
| FR-24 | Użytkownik może **rozpocząć pusty trening**. |
| FR-25 | Użytkownik może **rozpocząć trening według planu**: wybiera dzień planu i dotyka „Rozpocznij plan". Do treningu trafiają ćwiczenia i liczba serii z rozpiski. |
| FR-26 | Po rozpoczęciu sesji uruchamia się **licznik czasu trwania**. Użytkownik może go wstrzymać, wznowić i edytować. |
| FR-27 | W pustym treningu użytkownik dodaje ćwiczenia, wybierając je z podziałem na **partię mięśniową**, a także **funkcję mięśnia** lub **wzorzec ruchowy**. |
| FR-28 | Dla wybranego ćwiczenia użytkownik wpisuje kolejne serie: ciężar, liczba powtórzeń, RIR (numer serii nadawany automatycznie). |
| FR-29 | Pola formularza podpowiadają (placeholder) ciężar, powtórzenia i RIR z ostatniego treningu tego ćwiczenia. |
| FR-30 | Użytkownik zatwierdza **każdą serię osobno**. |
| FR-31 | Po zatwierdzeniu serii użytkownik może uruchomić **minutnik przerwy** przy danym ćwiczeniu, ustawiony na wybrany czas. Po upływie czasu aplikacja sygnalizuje to **wibracją lub dźwiękiem**. |
| FR-32 | Użytkownik może **zmienić ćwiczenie z planu**. Może skorzystać z podpowiedzi systemu (ćwiczenia o tym samym wzorcu ruchowym lub funkcji) albo wybrać dowolne inne ćwiczenie. |
| FR-33 | Użytkownik może dowolnie **zmieniać kolejność ćwiczeń** w trakcie sesji. |
| FR-34 | Użytkownik może dodać **notatkę do każdego ćwiczenia** w sesji. |
| FR-35 | Podsumowanie sesji przed zapisem pokazuje wszystkie ćwiczenia i serie. Użytkownik może je edytować lub usunąć przed finalizacją. |
| FR-36 | W podsumowaniu użytkownik może dodać **notatkę do całej sesji** (oraz nadać tytuł treningowi). |
| FR-37 | Zakończenie sesji zapisuje całość atomowo (trening → ćwiczenia → serie) i dodaje ją do historii. |
| FR-38 | Aktywna sesja jest utrzymywana lokalnie, więc zamknięcie aplikacji nie powoduje utraty danych (por. FR-10). |
| FR-39 | **Rekordy:** gdy w zatwierdzonej serii zostanie pobity rekord (**objętość**, **estymowane 1RM** lub **największy ciężar**), aplikacja wyświetla powiadomienie lub komunikat o rekordzie. |

### 2.6. Słownik ćwiczeń

| ID | Wymaganie |
|----|-----------|
| FR-40 | Aplikacja zawiera słownik ćwiczeń z opisem ich wykonania. |
| FR-41 | Każde ćwiczenie ma tagi: **partia mięśniowa**, **funkcja mięśnia**, **wzorzec ruchowy**. Słownik można przeglądać i filtrować po tych tagach. |
| FR-42 | Użytkownik może **utworzyć własne ćwiczenie**: nazwa, opis, tagi, przyporządkowanie do partii mięśniowej. |
| FR-43 | Użytkownik może edytować i usuwać swoje ćwiczenia. Ćwiczenia ze słownika podstawowego są tylko do odczytu. |

### 2.7. Historia treningów

| ID | Wymaganie |
|----|-----------|
| FR-44 | Historia to lista **kafelków**, od najnowszego. Kafelek pokazuje: tytuł, datę, czas trwania, tonaż, ćwiczenia i liczbę serii dla każdego ćwiczenia. |
| FR-45 | Po wejściu w kafelek użytkownik widzi **szczegóły** sesji: wszystkie serie (ciężar, powtórzenia, RIR), notatki do ćwiczeń i do sesji. |
| FR-46 | Tonaż sesji = Σ (ciężar × powtórzenia) po wszystkich seriach. |
| FR-47 | Użytkownik może **edytować** zapisany trening (serie, ćwiczenia, notatki, tytuł, czas). |
| FR-48 | Użytkownik może **usunąć** zapisany trening. |

### 2.8. Dashboard

*[DO OMÓWIENIA] Wstępnie, po wycięciu diety:*

| ID | Wymaganie |
|----|-----------|
| FR-49 | Dashboard jest ekranem startowym. Pokazuje skrót: passa treningowa, liczba treningów w bieżącym tygodniu, ostatni trening. |
| FR-50 | Z dashboardu można szybko rozpocząć trening (pusty lub wg planu). |

### 2.9. Panel progresu

| ID | Wymaganie |
|----|-----------|
| FR-51 | **Wykres objętości ogólnej** (np. tygodniowej) za wybrany okres wstecz. |
| FR-52 | **Kalendarz miesiąca** z zaznaczonymi dniami, w których odbył się trening, oraz informacją o **passie (streak)**. |

### 2.10. Nawigacja

| ID | Wymaganie |
|----|-----------|
| FR-53 | Główna nawigacja (dolny pasek): **Dashboard, Trening, Historia, Profil**. |
| FR-54 | Panel progresu i słownik ćwiczeń są dostępne z poziomu aplikacji (miejsce w nawigacji do ustalenia). |

### 2.11. Funkcje opcjonalne (analizy i podpowiedzi)

Funkcje z wersji webowej, które na razie nie wchodzą do zakresu podstawowego. Do dodania, jeśli starczy czasu.

| ID | Wymaganie |
|----|-----------|
| FR-55 | *Coach Advice*: status progresji ćwiczenia (nowe / progres / stagnacja / regresja) na podstawie dwóch ostatnich sesji, z rekomendacją zmiany obciążenia. |
| FR-56 | Automatyczne rozpoznawanie systemu treningowego (Full Body, Push Pull Legs, Upper/Lower itd.). |
| FR-57 | Trend objętości: porównanie bieżącego tygodnia z poprzednim w procentach. |
| FR-58 | Balans mięśniowy: udział partii w objętości z 7 dni i ostrzeżenie o pominiętych partiach. |
| FR-59 | Estymowane 1RM dla bojów (wyciskanie, przysiad, martwy ciąg). |
| FR-60 | Wykres progresji objętości wybranego ćwiczenia. |
| FR-61 | Wykres zmian wagi i obwodów w czasie. |

---

## 3. Wymagania niefunkcjonalne

### 3.1. Wydajność i architektura

| ID | Wymaganie |
|----|-----------|
| NFR-01 | Zapis treningu jest atomowy. Błąd zapisu nie zostawia „osieroconych" rekordów. |
| NFR-02 | Ekrany z danymi (dashboard, historia, progres) ładują się szybko (cel: < 2 s), ze wskaźnikiem ładowania. |
| NFR-03 | Operacje sieciowe i bazodanowe nie blokują interfejsu (korutyny Kotlin). |
| NFR-04 | Obliczenia pochodne (tonaż, 1RM, rekordy) dają te same wyniki w całej aplikacji. Miejsce ich wykonania zależy od wybranego stacku. |

### 3.2. Bezpieczeństwo

| ID | Wymaganie |
|----|-----------|
| NFR-05 | Hasła są hashowane. Komunikacja z serwerem przez HTTPS. |
| NFR-06 | Autoryzacja każdego żądania, izolacja danych per użytkownik (tożsamość z tokenu, nie z parametrów klienta). |
| NFR-07 | Aplikacja nie łączy się bezpośrednio z bazą danych i nie zawiera jej poświadczeń. |
| NFR-08 | Ochrona przed SQL injection (zapytania parametryzowane). |

### 3.3. Integralność i spójność danych

| ID | Wymaganie |
|----|-----------|
| NFR-09 | Spójność relacji trening → ćwiczenia → serie. Usunięcie treningu usuwa jego ćwiczenia i serie. |
| NFR-10 | Unikalność nazwy użytkownika i e-maila, walidacja po stronie serwera i klienta. |
| NFR-11 | Poprawna obsługa braku danych (puste wartości, brak serii) bez błędów w UI. |
| NFR-12 | Walidacja wprowadzanych danych (ciężar, powtórzenia, RIR w sensownych zakresach). |

### 3.4. Użyteczność i wygląd (UI/UX)

| ID | Wymaganie |
|----|-----------|
| NFR-13 | **Ciemny motyw**: ciemne tło i karty, akcenty zielono-turkusowe (gradient) na przyciskach, czerwień dla akcji destrukcyjnych (wylogowanie, usuwanie). |
| NFR-14 | Czcionka **Poppins**. Ikony wektorowe oraz grafiki partii mięśniowych. |
| NFR-15 | Podejście **mobile-first**: obsługa jedną ręką, duże elementy dotykowe (≥ 48 dp), wygodne w użyciu na siłowni. |
| NFR-16 | Spójny wygląd komponentów (karty, kafelki, okna modalne, formularze). |
| NFR-17 | Czytelne komunikaty błędów, *empty states*, animacje potwierdzeń. Komunikat o rekordzie jest wyraźny, ale nie blokuje treningu. |
| NFR-18 | Język interfejsu: polski. |
| NFR-19 | Dostępność: odpowiedni kontrast, opisy treści dla ikon (contentDescription). |
| NFR-20 | Szybkie wprowadzanie serii: minimum dotknięć i poprawna klawiatura numeryczna. |

### 3.5. Niezawodność

| ID | Wymaganie |
|----|-----------|
| NFR-21 | Aktywna sesja treningowa (czas, ćwiczenia, serie, notatki) przetrwa zminimalizowanie i zamknięcie aplikacji, obrót ekranu i restart telefonu. |
| NFR-22 | Licznik czasu sesji i minutnik przerwy działają poprawnie również przy wygaszonym ekranie lub aplikacji w tle. Sygnał końca przerwy jest słyszalny lub wyczuwalny. |
| NFR-23 | Tryb gościa działa w pełni lokalnie, bez internetu. |
| NFR-24 | Obsługa błędów sieciowych (timeout, brak połączenia) z możliwością ponowienia. |

### 3.6. Przenośność i środowisko

| ID | Wymaganie |
|----|-----------|
| NFR-25 | Aplikacja natywna na Androida, napisana w **Kotlinie**. |
| NFR-26 | Minimalna wersja Androida do ustalenia (propozycja: API 26+). Obsługa różnych rozmiarów ekranu. |
| NFR-27 | Pozostałe elementy stacku (baza, backend, biblioteki) do ustalenia. |

### 3.7. Utrzymanie i rozwój

| ID | Wymaganie |
|----|-----------|
| NFR-28 | Kod modularny, z podziałem na warstwy (UI / logika / dane). Wersjonowanie w Git. |
| NFR-29 | Rozszerzalność: dodawanie ćwiczeń, tagów i funkcji bez zmian w strukturze danych. |
| NFR-30 | Dokumentacja techniczna i instrukcja uruchomienia, w tym konto testowe. |

---

## 4. Kwestie otwarte

1. Co się dzieje z danymi gościa po założeniu konta (przeniesienie czy utrata)?
2. Czy dane zalogowanego użytkownika są też przechowywane lokalnie (offline, synchronizacja)?
3. Czy pomiary ciała można edytować i usuwać (w wersji webowej były niezmienne)?
4. Jaki wzór 1RM stosujemy do rekordów (w wersji webowej: Wathen)?
5. Co dokładnie oznacza „rekord objętości": objętość serii, ćwiczenia czy całej sesji?
6. Czy tag „funkcja mięśnia" i „wzorzec ruchowy" mają stałe słowniki wartości?
7. Zawartość i miejsce w nawigacji dla panelu progresu, słownika ćwiczeń i kreatora planu.
8. Treść dashboardu.

---

## 5. Notatki

*(miejsce na kolejne pomysły)*
