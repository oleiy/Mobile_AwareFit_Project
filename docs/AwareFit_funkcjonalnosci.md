# AwareFit – lista funkcjonalności systemu

Zestawienie powstało na podstawie **wszystkich plansz** z projektu ekranów „AwareFit – projekt ekranów" (grupy A–O, ok. 140 plansz) oraz dokumentu `AwareFit_wymagania.md`.

- **Ekrany** wskazują numery plansz z canvasa (np. B1 = Start z aktywną sesją, K11 = Dodaj pomiar).
- **FR** wskazuje powiązane wymagania z dokumentu wymagań. „—" oznacza funkcję, która pojawiła się w projekcie, a której nie ma jeszcze w wymaganiach.
- Zakres odpowiada temu, co jest **zaprojektowane**. Rzeczy świadomie odłożone i luki są wymienione w rozdziałach 15 i 16.

Układ aplikacji: dolna nawigacja ma cztery pozycje: **Start, Trening, Progres, Historia**. Profil i ustawienia konta otwierają się z ikony avatara w górnym pasku (panel „Konto").

---

## 1. Wejście i konto (grupa A)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-01 | Ekran powitalny z trzema ścieżkami: Zaloguj się, Utwórz konto, Kontynuuj jako gość. Podpowiedź, że dane gościa zapisują się tylko na tym urządzeniu. | A1 | FR-01 |
| F-02 | Tryb gościa: pełna obsługa aplikacji bez konta i bez internetu. | A1 | FR-01, NFR-23 |
| F-03 | Logowanie nazwą użytkownika i hasłem. Przy błędnych danych komunikat „Nieprawidłowy login lub hasło". Link do rejestracji. | A2, A3 | FR-05, FR-06 |
| F-04 | Rejestracja: nazwa użytkownika, e-mail, hasło, imię, nazwisko, płeć. | A4 | FR-02 |
| F-05 | Walidacja rejestracji: format e-maila, unikalność nazwy i e-maila, komunikat przy konkretnym polu. | A5 | FR-03, NFR-10 |
| F-06 | Wykrycie danych gościa po zalogowaniu: podsumowanie liczby treningów, planów i pomiarów oraz propozycja przeniesienia na konto. | A6 | pyt. otwarte 1 |
| F-07 | Przeniesienie danych gościa na konto: pasek postępu i ekran potwierdzenia „Dane przeniesione". Po przeniesieniu dane znikają z konta gościa. | A7, A8 | pyt. otwarte 1 |
| F-08 | „Nie teraz": potwierdzenie odroczenia przeniesienia, dane gościa zostają na urządzeniu. Dopóki są, zalogowany ma w panelu „Konto” pozycję **Przenieś dane gościa**, która otwiera ten sam ekran (27.12.2026). | A9 | — |

## 2. Start (Dashboard) i panel konta (grupa B)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-09 | Ekran startowy po zalogowaniu (Dashboard). Od 26.12.2026 w górnym pasku powitanie z imieniem i zdanie zależne od pory dnia i planu. | B1, B4 | FR-49 |
| F-10 | Passa treningowa nad kartą planu, bez własnej karty (26.12.2026): wiersz z liczbą tygodni z rzędu i celem („2 z 3 w tym tygodniu”), pod nim przewijany pasek dni z dzisiejszym na środku, ze stanami: trening zaliczony, dzień bez treningu, dziś, przed Tobą. | B1 | FR-49, FR-52 |
| F-11 | **Objętość tygodniowa** (od 27.12.2026 zamiast mapy mięśni, która jest w Progresie): kafelek z tym i poprzednim tygodniem oraz słupkami z 8 tygodni, prowadzi do Progresu. Pod kafelkami **ostatnie rekordy**: rysunek i nazwa ćwiczenia, rodzaj, data, wynik, przyrost i „Wszystkie”. | — | FR-58 |
| F-12 | Kafelek masy ciała: ostatnia waga, zmiana i linia ostatnich pomiarów, przycisk **Dodaj pomiar** (słownik jest w panelu „Konto”). | B1 | — |
| F-13 | Karta „Plan na dziś": dzień planu z aktywnego systemu (np. Push A, liczba ćwiczeń) z przyciskiem **Rozpocznij**, na górze ekranu. Po treningu „Zrobione dzisiaj”, a w dzień bez planu najbliższy plan. | B1 | FR-23, FR-50 |
| F-14 | Przycisk **Pusty trening** na Starcie, w karcie planu pod **Rozpocznij** (27.12.2026). | B1 | FR-24, FR-50 |
| F-15 | Dwa warianty ekranu: z aktywną sesją i bez niej. Przy aktywnej sesji zamiast planu jest karta **„Trwa trening”**: nazwa, zrobione ćwiczenia i serie, czas, przerwa, wstrzymanie i „Wróć do treningu”. W pustym treningu sylwetka na karcie zapełnia się kolorem w miarę dodawania ćwiczeń (27.12.2026). | B1, B4 | — |
| F-16 | **Baner aktywnej sesji** widoczny w zakładkach Trening, Progres i Historia (na Starcie to samo jest na karcie): nazwa treningu, „Ćwiczenie N z M" (pierścień postępu), czas, przycisk wstrzymania/wznowienia. Dotknięcie wraca do sesji. Warianty: trwa, wstrzymany, przerwa między seriami (odliczanie w drugiej linii). | B3 | FR-10, FR-26 |
| F-17 | Ikona powiadomień z licznikiem nieprzeczytanych w górnym pasku każdej zakładki. Lista: ukończone treningi, progi liczby treningów, tygodnie z rzędu i cel tygodnia. | B1 | — |
| F-18 | **Panel „Konto"** (boczny panel z avatara): imię, nazwisko i nazwa użytkownika, liczba wszystkich treningów, łączny czas, objętość i rekordy (27.12.2026) oraz pozycje Przenieś dane gościa (tylko gdy są, F-08), Pomiary ciała, Słownik ćwiczeń, Ustawienia, Wyloguj się. Profil, a z niego jego edycję, otwiera wiersz z nazwą. | B2, B5 | FR-08, FR-11 |

## 3. Trening: systemy i plany do uruchomienia (grupa C)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-19 | Zakładka „Trening" pokazuje aktywny **system treningowy** (np. Push Pull Legs) i jego plany dni jako karty przewijane w poziomie („Plany w systemie, 1 z 4"). | C1, C5 | FR-20 |
| F-20 | Karta planu dnia: dzień tygodnia, nazwa, partie, pierwsze 3 ćwiczenia z układem serii (np. 4 × 6–8), „+ N więcej", podsumowanie (liczba ćwiczeń, serii, szacowany czas), przycisk **Rozpocznij** i edycja planu. Plan przypadający na dziś jest oznaczony „Dziś". | C1, C2 | FR-23, FR-25 |
| F-21 | Wybór systemu treningowego z listy (np. Push Pull Legs, Upper Lower, Full Body A/B) oraz skrót „Nowy system". | C3, C7 | FR-20 |
| F-22 | Skróty na dole zakładki: **Nowy system**, **Nowy plan dnia**, **Pusty trening**. | C1 | FR-24 |
| F-23 | Stan pusty, gdy nie ma żadnych planów. | C4, C8 | NFR-17 |
| F-24 | Warianty z aktywną sesją i bez niej. | C1–C8 | — |

## 4. Tworzenie systemu i planu (grupa I)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-25 | Utworzenie nowego systemu treningowego (nazwa) z walidacją (błąd nazwy). | I1, I2 | FR-20 |
| F-26 | Widok systemu: stan pusty lub lista planów dni z podsumowaniem (partie, liczba ćwiczeń i serii) oraz skrót „Dodaj plan dnia". | I3, I4 | FR-20, FR-22 |
| F-27 | Menu systemu (⋮): **Zmień nazwę**, **Usuń system** (z potwierdzeniem). „Duplikuj system” z planszy wypadł z zakresu (25.12.2026). | I5, I6 | FR-22 |
| F-28 | Opcje planu dnia (⋮ przy planie). | I4 | FR-22 |
| F-29 | Nowy plan dnia: nazwa planu, wybór dnia tygodnia, dodawanie ćwiczeń (wybór partii kafelkami). | I7, I8 | FR-20, FR-21 |
| F-30 | Edytor planu: dla każdego ćwiczenia **serie z zakresem powtórzeń (od–do) i RIR**, dodawanie i usuwanie serii, domyślny czas przerwy ćwiczenia, notatka do ćwiczenia w planie. | I9, I10, I11 | FR-21 |
| F-31 | Zmiana kolejności ćwiczeń w planie. | I12 | FR-22 |
| F-32 | **Panel „Balans mięśniowy"** w edytorze i widoku systemu: przełącznik „Ten dzień / Cały system", liczba serii tygodniowo, partie w zakresie / poniżej / powyżej (cel 10–20 serii na partię, serie pomocnicze liczą się jako ½), rozwinięcie funkcji partii, ostrzeżenie o pominiętych partiach. Wariant dla pustego planu. | I13–I18 | FR-58 |

## 5. Pusty trening i dodawanie ćwiczeń (grupa D)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-33 | Rozpoczęcie pustego treningu, ekran pustej sesji. | D1 | FR-24 |
| F-34 | **Wybór ćwiczenia** (to samo okno służy do dodawania do sesji, do planu, do zamiany i jako słownik): lista z sekcją „Ostatnio używane", wyszukiwarka, filtr **partii mięśniowej** (kafelki z grafikami), filtr **funkcji mięśnia**, osobna obsługa cardio (bez funkcji), stany: filtr aktywny, brak wyników, zaznaczone. | D2–D10 | FR-27, FR-41 |
| F-35 | **Szczegóły ćwiczenia** (arkusz): zakładki Informacje, Jak wykonać i Historia (25.12.2026). Informacje: rekordy (1RM, największy ciężar, najlepsza objętość serii), wykres postępu (przełącznik 1RM / ciężar / objętość), partie główne i drugorzędne. Jak wykonać: rysunki albo zdjęcie, instrukcja i wskazówka. Historia: poprzednie wykonania. Przycisk „Dodaj do treningu". | D11–D13 | FR-40, FR-41 |
| F-36 | Sesja z ćwiczeniem: **tabela serii** (numer serii, „Poprzednio", kg, powtórzenia, RIR), dodawanie serii, dodawanie ćwiczenia. | D14 | FR-28 |
| F-37 | **Podpowiedź z poprzedniego treningu** w kolumnie „Poprzednio" i w polach formularza. | D14 | FR-29 |
| F-38 | Zatwierdzanie **każdej serii osobno** (przycisk ✓ przy serii). | D14, D15 | FR-30 |
| F-39 | Kilka ćwiczeń w sesji: ukończone ćwiczenia zwijają się do jednego wiersza (liczba serii i objętość), aktywne jest rozwinięte. | D15 | — |
| F-40 | Notatka do ćwiczenia (okno z licznikiem znaków). | D16 | FR-34 |
| F-41 | Odrzucenie treningu z potwierdzeniem. | D17 | — |
| F-42 | Zakończenie treningu; pytanie tylko przy niezatwierdzonych seriach albo zmianach w planie (26.12.2026). | D18 | FR-37 |

## 6. Trening z planu (grupa E)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-43 | Start sesji z planu: do treningu trafiają ćwiczenia i liczba serii z rozpiski. Nagłówek pokazuje nazwę planu, system i postęp „N z M ćwiczeń". | E1 | FR-23, FR-25 |
| F-44 | Wiersze serii z celem z planu (zakres powtórzeń i RIR jako podpowiedź) oraz poprzednim wynikiem. | E1, E2 | FR-25, FR-29 |
| F-45 | Prowadzenie przez plan: pierwsze ćwiczenie w trakcie, kolejne „do wykonania", po ukończeniu przejście do następnego. | E2, E3 | FR-25 |
| F-46 | Stan „Wszystkie ćwiczenia ukończone". | E4 | — |
| F-47 | **Opcje ćwiczenia w sesji**: Zamień ćwiczenie, Pomiń ćwiczenie, Zmień czas przerwy, Szczegóły i historia, Usuń z treningu. Przy ćwiczeniach ze sztangą i na maszynie Smitha także **Talerze**: kalkulator, co założyć na każdą stronę gryfu, z zaznaczaniem posiadanych talerzy i gryfem 0–20 kg; otwiera go też przycisk nad klawiaturą podczas wpisywania ciężaru (26.12.2026). | E5 | FR-32 |
| F-48 | Zakończenie i odrzucenie treningu z potwierdzeniem. | E6, E7 | FR-37 |

## 7. Kolejność, notatka i podsumowanie treningu (grupa F)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-49 | Zmiana kolejności ćwiczeń w trakcie sesji (lista, przeciąganie). Wariant dla pustego treningu. | F1–F3 | FR-33 |
| F-50 | Notatka do całego treningu. | F4 | FR-36 |
| F-51 | **Podsumowanie treningu** przed zapisem: statystyki, lista ćwiczeń z seriami i objętością. | F5, F6 | FR-35 |
| F-52 | Tytuł treningu: dla treningu z planu wczytany z planu, dla pustego treningu wpisywany przez użytkownika (walidacja pustej nazwy). | F5, F7, F8 | FR-36 |
| F-53 | Zapis treningu do historii (atomowo: trening → ćwiczenia → serie). | F5–F8 | FR-37, NFR-01 |

## 8. Rekordy w trakcie treningu (grupa G)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-54 | Wykrywanie rekordu po zatwierdzeniu serii: **największy ciężar**, **szacowane 1RM** i **najlepsza objętość serii**. | G1–G3 | FR-39 |
| F-55 | Powiadomienie „Nowy rekord!" (snackbar) nie blokuje treningu. Wariant dla treningu z planu i dla pustego. | G1, G2 | FR-39, NFR-17 |
| F-56 | Szczegóły rekordu (arkusz): który rekord, wynik, poprzedni wynik i przyrost. | G3 | FR-39 |
| F-57 | Oznaczenie serii z rekordem w tabeli. Złoty kolor jest zarezerwowany wyłącznie dla rekordów. | G1–G3 | FR-39 |

## 9. Liczniki czasu (grupa M)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-58 | **Licznik czasu treningu** (arkusz): czas, status Trwa / Wstrzymany, przyciski **Wstrzymaj / Wznów** i **Edytuj czas**. | M1, M2 | FR-26 |
| F-59 | Ręczna korekta czasu trwania treningu (godziny, minuty, sekundy). | M3 | FR-26 |
| F-60 | **Minutnik przerwy** po zatwierdzeniu serii: pierścień z odliczaniem, przyciski **−15 s / +15 s**, wstrzymanie, „Pomiń przerwę". | M4 | FR-31 |
| F-61 | Koniec przerwy: komunikat „Czas na serię", „Dodaj 15 s przerwy", zamknięcie. Sygnał dźwiękowy lub wibracja realizowane natywnie. | M5 | FR-31, NFR-22 |
| F-62 | **Domyślny czas przerwy** ćwiczenia (czas w minutach i sekundach lub gotowe wartości 0:30 do 5:00; zakres 0:05 do 30:00). | M6 | FR-31 |

## 10. Zamiana ćwiczenia (grupa N)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-63 | „Zamień ćwiczenie": wybór sposobu: **podobne** (ćwiczenia o tej samej funkcji) albo **dowolne**. | N1 | FR-32 |
| F-64 | Lista podobnych ćwiczeń z kontekstem „Zamieniasz: … Funkcja: …", wybór jednego. | N2, N3 | FR-32 |
| F-65 | Brak podobnych: stan pusty z przejściem do wyboru dowolnego ćwiczenia. | N4 | FR-32 |
| F-66 | Wybór dowolnego ćwiczenia (pełny picker). | N5 | FR-32 |
| F-67 | Potwierdzenie zamiany, gdy w ćwiczeniu są już zaliczone serie. | N6 | FR-32 |

## 11. Edycja treningu i historia (grupy H i L)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-68 | **Historia** jako lista od najnowszego, z tabelami (nie kafelkami), pogrupowana miesiącami, z podsumowaniem miesiąca (liczba treningów, łączny tonaż, słupki objętości kolejnych treningów). Wiersz: dzień, tytuł, partie, czas i tonaż, liczba rekordów i sylwetka z partiami; godzina, system i liczba serii po rozwinięciu (27.12.2026). | H1, H4 | FR-44, FR-46 |
| F-69 | Rozwinięcie treningu: tabele ćwiczeń z seriami (ciężar, powtórzenia, RIR), notatki do ćwiczeń i do treningu. | H2, H3, H5 | FR-45 |
| F-70 | Filtr **miesiąca** (wybór miesiąca) i filtr **zakresu dat** (kalendarz dwumiesięczny), aktywny filtr widoczny na liście, wyczyszczenie filtra. | H6–H8 | — |
| F-71 | Stany puste: brak treningów, brak wyników filtra. | H11, H12 | NFR-17 |
| F-72 | **Menu treningu (⋮)**: Edytuj trening, Dodaj ćwiczenie, Usuń trening. | H9, SummaryMenu L1 | FR-47, FR-48 |
| F-73 | Usuwanie treningu z potwierdzeniem (usuwa też jego ćwiczenia i serie). | H10 | FR-48, NFR-09 |
| F-74 | **Menu ćwiczenia (⋮)** przy każdym ćwiczeniu, zarówno w podsumowaniu przy zakończeniu, jak i w historii: edycja serii, zamiana, usunięcie. | L2, L8 | FR-35, FR-47 |
| F-75 | Usuwanie ćwiczenia z treningu (z potwierdzeniem), w podsumowaniu i w historii. | L3, L9 | FR-35, FR-47 |
| F-76 | **Edycja serii ćwiczenia** (ciężar, powtórzenia, RIR, dodawanie i usuwanie serii) z pytaniem „Zapisać zmiany?" przy wyjściu. | L4, L5 | FR-35, FR-47 |
| F-77 | **Edycja treningu**: tytuł, data, notatka oraz czas trwania (dialog z godzinami, minutami i sekundami). | L6, L7 | FR-47 |

## 12. Progres (grupa J)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-78 | Zakładka **Progres** z przełącznikiem okresu 4 / 8 / 12 tygodni / Rok. | J1, J2, J9 | FR-51 |
| F-79 | **Objętość tygodniowa**: wykres słupkowy, wartość bieżącego tygodnia („jeszcze trwa"), ostatni pełny tydzień i zmiana procentowa względem poprzedniego. Widok roczny z wybranym słupkiem. | J1, J3, J9 | FR-51, FR-57 |
| F-80 | **Kalendarz miesiąca** z oznaczonymi dniami treningu i dniami z rekordem, nawigacja po miesiącach, passa (w dniach i tygodniach), cel tygodniowy (np. 3 treningi). Przycisk **„Podsumowanie miesiąca”** (26.12.2026): treningi, objętość, czas, serie, najlepszy rekord, najczęstsza partia, największy postęp i porównanie z poprzednim miesiącem. | J3 | FR-52 |
| F-81 | Dotknięcie dnia w kalendarzu pokazuje trening z tego dnia. | J4 | — |
| F-82 | **Ostatnie rekordy** (karty z typem rekordu, datą i przyrostem) oraz pełna lista „Wszystkie rekordy". | J5, J12 | FR-39 |
| F-83 | **Balans partii** w Progresie (udział partii w objętości z 7 dni, z mapą mięśni) i ekran szczegółów z listą partii, zakresem i statusem. | J6, J13 | FR-58 |
| F-84 | **Ćwiczenie w czasie**: wybór ćwiczenia z listy i wykres postępu 1RM / ciężar / objętość. | J7, J8 | FR-60 |
| F-85 | **Szczegóły ćwiczenia – progres**: szacowane 1RM i zmiana od początku okresu, krótka ocena trendu z dwóch ostatnich sesji, rekordy w ćwiczeniu, tabela ostatnich sesji (data, najlepsza seria, 1RM). Warianty: progres, regresja, nowe ćwiczenie. 1RM liczone wzorem Wathena. Ocena trendu i tabela sesji wypadły z zakresu (25.12.2026). | J14–J17 | FR-55, FR-59 |
| F-86 | Stany: mało danych, brak danych. | J10, J11 | NFR-11, NFR-17 |

## 13. Profil, pomiary i słownik (grupy K i O)

| ID | Funkcja | Ekrany | FR |
|----|---------|--------|----|
| F-87 | **Profil**: avatar, imię i nazwisko, nazwa użytkownika, e-mail, płeć, data urodzenia (nieobowiązkowa). Wariant dla gościa z przejściem do logowania lub rejestracji. | K1, K4 | FR-11, FR-12, FR-13 |
| F-88 | **Edycja profilu** z walidacją (np. zajęty e-mail) i pytaniem „Odrzucić zmiany?". | K6–K8 | FR-14 |
| F-89 | **Wylogowanie** z potwierdzeniem. | K9 | FR-08 |
| F-90 | **Usunięcie konta** z potwierdzeniem hasłem. | K10 | FR-15 |
| F-91 | Karta pomiarów na profilu: ostatnie wartości w siatce z datą ostatniej aktualizacji, stan pusty „Brak pomiarów". | K2, K3 | FR-18, FR-19 |
| F-92 | **Dodanie pomiaru**: waga, wzrost, obwody w cm (klatka, biceps, talia, pas, biodra, udo; talia zamiast szyi od 27.12.2026). Wszystkie pola opcjonalne, walidacja zakresów, potwierdzenie „Pomiar zapisany". „Jak mierzyć” pokazuje na sylwetce, gdzie przyłożyć taśmę, i opisuje każdy obwód. | K5, K11–K13 | FR-16 |
| F-93 | **Historia pomiarów**: tabela z datą i zmianami względem poprzedniego pomiaru, rozwijany wiersz ze szczegółami. Tylko dodawanie i podgląd, bez edycji i usuwania. | K14, K15 | FR-17, pyt. otwarte 3 |
| F-94 | **Słownik ćwiczeń**: przeglądanie i filtrowanie (partia, funkcja) tym samym oknem co wybór ćwiczenia do planu, ze szczegółami ćwiczenia. | O1, O2 | FR-40, FR-41 |

---

## 14. Elementy wspólne (przekrojowe)

| ID | Funkcja | FR / NFR |
|----|---------|----------|
| F-95 | Spójny motyw zgodny z Material Design 3, ciemny (domyślny) albo jasny, do wyboru w Ustawieniach (górny pasek, dolna nawigacja, arkusze, dialogi, menu, pola tekstowe, przyciski, chipy). Czerwień tylko dla akcji destrukcyjnych, złoto tylko dla rekordów. | NFR-13, NFR-16 |
| F-96 | Status zawsze oznaczony ikoną, tekstem i kolorem jednocześnie. | NFR-19 |
| F-97 | Cele dotykowe co najmniej 48 dp, obsługa jedną ręką, klawiatura numeryczna przy wpisywaniu serii. | NFR-15, NFR-20 |
| F-98 | Stany puste i komunikaty błędów na większości ekranów. | NFR-11, NFR-17 |
| F-99 | Potwierdzenia przed każdą operacją destrukcyjną (usuwanie treningu, ćwiczenia, systemu, konta, odrzucenie treningu). | — |
| F-100 | Zachowanie aktywnej sesji po zminimalizowaniu aplikacji (baner, wznowienie z banera). | FR-10, FR-38, NFR-21 |

---

## 15. Decyzje projektowe różniące się od dokumentu wymagań

1. **Nawigacja.** W projekcie: Start, Trening, Progres, Historia. Profil jest w panelu „Konto" (FR-53 mówi o Dashboard, Trening, Historia, Profil). Progres ma własną zakładkę, a słownik jest w panelu „Konto" i na Starcie.
2. **Własne ćwiczenia (FR-42, FR-43)** zostały usunięte z zakresu i przeniesione do funkcji opcjonalnych. Słownik jest tylko do odczytu.
3. **Chwyt** jako tag ćwiczenia został pominięty.
4. **Pomiary ciała**: tylko dodawanie nowego pomiaru, bez edycji i usuwania (odpowiedź na pytanie otwarte 3).
5. **Słownik ćwiczeń** to ten sam widok co wybór ćwiczenia do planu (pytanie otwarte 7).
6. **System treningowy** zastąpił nazwę „grupa" i jest nadrzędny wobec planów dni. Plan dnia należy do systemu.
7. **Funkcje opcjonalne, które weszły do projektu:** balans mięśniowy (FR-58), szacowane 1RM (FR-59), wykres progresji ćwiczenia (FR-60), trend objętości (FR-57), ocena progresji ćwiczenia (FR-55, częściowo).
8. **Wzór 1RM:** Wathen (pytanie otwarte 4). **Rekordy:** największy ciężar, szacowane 1RM, najlepsza objętość serii (pytanie otwarte 5: objętość liczona dla serii).
9. **Edycja zapisanego treningu** (FR-47) obejmuje serie, ćwiczenia, tytuł, datę, notatkę i czas.
10. **Dodatki ponad wymagania:** duplikowanie systemu, pominięcie ćwiczenia, ±15 s w minutniku, domyślny czas przerwy ćwiczenia, filtr historii po miesiącu i zakresie dat, kalendarz z rekordami, cel tygodniowy.

## 16. Luki i rzeczy do uzupełnienia

- **Ustawienia** (pozycja w panelu „Konto") nie mają ekranu.
- **Powiadomienia** nie mają planszy; treść i działanie ustalono 25.12.2026.
- **Cel tygodniowy** (np. „3 treningi") jest pokazany w kalendarzu, ale nie ma ekranu jego ustawiania.
- **Wykres wagi i obwodów w czasie** (FR-61) nie jest zaprojektowany. Pomiary są tylko w tabeli.
- **Automatyczne rozpoznawanie systemu** (FR-56) i pełne **Coach Advice** z rekomendacją obciążenia (FR-55) nie wchodzą do zakresu.
- **Gość i własne ćwiczenia:** plansza A6 pokazuje „Własne ćwiczenia: 2", co jest sprzeczne z decyzją o usunięciu własnych ćwiczeń.
- **Dane przykładowe w kilku miejscach są niespójne**: nagłówek miesiąca w Historii (43 367 kg) i kropki na przyszłych dniach, objętości tygodniowe na Starcie kontra Progres. To uwaga do poprawy przed prezentacją, nie funkcja.
- **Wybór daty** w edycji treningu nie ma osobnego okna wyboru daty.
- **Sygnał końca przerwy** (dźwięk, wibracja) oraz utrzymanie licznika przy wygaszonym ekranie to funkcje natywne, bez ekranu.
- **Zmiana kolejności ćwiczeń** wymaga alternatywy dla przeciągania (przyciski góra/dół) ze względu na dostępność.
