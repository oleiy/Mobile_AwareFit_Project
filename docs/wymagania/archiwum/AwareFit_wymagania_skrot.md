# AwareFit – aplikacja mobilna (Kotlin)

**Przedmiot:** Programowanie Urządzeń Mobilnych

## 1. Opis

AwareFit to mobilny dziennik treningowy dla osób trenujących siłowo, napisany w Kotlinie. Aplikacja jest rozwinięciem wcześniejszego projektu webowego (PHP + PostgreSQL). Nie służy tylko do zapisywania serii: pomaga zaplanować trening, przeprowadza użytkownika przez sesję na siłowni i pokazuje postępy. Nowa wersja dodaje m.in. kreator planów treningowych, tryb gościa, minutnik przerw, rekordy i analizę objętości na partie mięśniowe. Moduł diety z wersji webowej został pominięty.

## 2. Wymagania funkcjonalne

**Konto i profil**
- Korzystanie z aplikacji jako gość (bez logowania) albo po założeniu konta (rejestracja, logowanie loginem i hasłem, wylogowanie).
- Zapamiętana sesja logowania, a dane użytkownika są widoczne tylko dla niego.
- Profil z możliwością edycji danych i usunięcia konta. Dla gościa profil działa jako konto gościa.

**Pomiary ciała (opcjonalne)**
- Dodawanie własnych pomiarów (waga, wzrost, obwody) i przeglądanie ich historii.

**Słownik ćwiczeń**
- Każde ćwiczenie ma zdjęcie, instrukcję wykonania i tagi: partia mięśniowa, funkcja mięśnia, wzorzec ruchowy, chwyt.
- Wyszukiwanie i filtrowanie po tagach. Użytkownik może tworzyć własne ćwiczenia.

**Kreator planów treningowych**
- Tworzenie planów (tytuł, dzień tygodnia, ćwiczenia, serie, zakres powtórzeń, czas przerwy, notatki) oraz łączenie ich w grupy (np. Push Pull Legs).
- Panel boczny z analizą objętości: serie na partię mięśniową (1 seria dla partii głównej, ½ dla pomocniczych), dla planu oraz tygodniowo dla grupy.

**Sesja treningowa**
- Start pustego treningu lub treningu według planu („Rozpocznij plan").
- Licznik czasu sesji (pauza, edycja) i minutnik przerwy po każdej serii z sygnałem wibracją lub dźwiękiem.
- Wpisywanie i zatwierdzanie serii osobno (ciężar, powtórzenia, RIR) z podpowiedzią wartości z poprzedniego treningu.
- Zmiana ćwiczenia z planu (z podpowiedzią podobnych), zmiana kolejności ćwiczeń, notatki do ćwiczeń i do całej sesji.
- Podsumowanie z możliwością edycji przed zapisem oraz komunikat o pobitym rekordzie (objętość, 1RM, największy ciężar).
- Sesja pozostaje aktywna po zminimalizowaniu lub zamknięciu aplikacji.

**Historia i progres**
- Historia treningów w formie kafelków (tytuł, data, czas, tonaż, ćwiczenia i serie) ze szczegółami po wejściu. Edycja i usuwanie zapisanych treningów.
- Panel progresu: wykres objętości za wybrany okres oraz kalendarz miesiąca z zaznaczonymi treningami i passą (streak).

**Nawigacja:** Dashboard, Trening, Historia, Profil.

**Funkcje opcjonalne:** rekomendacje progresji, rozpoznawanie systemu treningowego, balans mięśniowy, estymacja 1RM, wykresy progresji ćwiczeń i pomiarów.

## 3. Wymagania niefunkcjonalne

*(wersja wstępna, do doprecyzowania po wyborze stacku)*

- **Technologia:** aplikacja mobilna w Kotlinie. Pozostałe elementy stacku zostaną ustalone w dalszych etapach.
- **Wydajność:** płynne działanie podczas treningu, szybkie ładowanie ekranów z danymi.
- **Niezawodność:** sesja treningowa, licznik i minutnik działają także w tle i po zamknięciu aplikacji. Zapis treningu jest spójny. Tryb gościa działa offline. Błędy i brak danych nie przerywają pracy.
- **Bezpieczeństwo:** hasła nie są przechowywane jawnie, a użytkownik ma dostęp tylko do własnych danych.
- **Użyteczność:** interfejs po polsku, ciemny motyw, obsługa jedną ręką, duże elementy dotykowe, szybkie wprowadzanie serii, spójny wygląd i podstawowa dostępność.
- **Utrzymanie:** modularny kod, wersjonowanie w Git, możliwość rozbudowy, dokumentacja techniczna.
