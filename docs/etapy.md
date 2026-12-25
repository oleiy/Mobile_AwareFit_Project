# AwareFit – etapy wdrożenia

Lista, według której powstaje aplikacja. Autor pisze **„kolejny etap”**, a kolejność pracy opisuje `../android/CLAUDE.md`. Terminy i ryzyko są w `plan_wdrozenia.md` (rozdział 7).

Przy każdym etapie: **Plansze** pokazują, skąd bierzemy wygląd i działanie; **Korekty** mówią, co robimy inaczej niż na planszy (oprócz ogólnych zasad z `zasady_ui.md`); **Bez** to elementy widoczne na planszy, które dojdą później. Takich elementów nie rysujemy jako nieaktywnych ani pustych.

F-95–F-99 (motyw, statusy, cele dotykowe, stany puste, potwierdzenia) obowiązują w każdym etapie.

## Stan

| Etap | Nazwa | Stan |
|---|---|---|
| 1 | Fundament | **zaakceptowany** (23.12.2026) |
| 2 | Słownik ćwiczeń | zaakceptowany (23.12.2026) |
| 3 | Pusty trening: serie i zapis | zaakceptowany (24.12.2026) |
| 4 | Liczniki i ciągłość treningu | zaakceptowany (24.12.2026) |
| 5a | Systemy i plany: tworzenie | zaakceptowany (24.12.2026) |
| 5b | Zakładka Trening i trening z planu | zaakceptowany (24.12.2026) |
| 6 | Historia i Start | zaakceptowany (24.12.2026) |
| 7 | Sprawdzenie rdzenia | zaakceptowany (24.12.2026) |
| 8 | Rekordy i balans | zaakceptowany (24.12.2026) |
| 9 | Progres | zaakceptowany (25.12.2026) |
| 10 | Konta i dane gościa | zaakceptowany (25.12.2026) |
| 11 | Edycja zapisanych treningów | zaakceptowany (25.12.2026) |
| 12 | Zamiana, pomijanie, notatki, kolejność | zaakceptowany (25.12.2026) |
| 13 | Własne ćwiczenia, pomiary, Ustawienia | zaakceptowany (25.12.2026) |
| 14a | „Jak wykonać”, balans, karta pomiarów | **zaakceptowany** (25.12.2026) |
| 14b | Powiadomienia i przypomnienie | zaakceptowany (25.12.2026) |
| 14c | Jasny motyw | zaakceptowany (25.12.2026) |
| 15 | Poprawki i testy | **zaakceptowany** 26.12.2026 |

Do commita etapu 1 należą też porządki w plikach z 23.12.2026 (przeniesienia do `_archiwum/` i `docs/opisy/`, mapa w `../CLAUDE.md`).

Stany: puste, **w trakcie**, **czeka na akceptację**, **zaakceptowany** (z datą).

---

## Rdzeń

### 1. Fundament

- **Funkcje:** F-02, F-95.
- **Zakres:** projekt, baza z pełnym schematem, motyw i czcionka Poppins, cztery zakładki, gość tworzony przy pierwszym uruchomieniu.
- **Plansze:** górny i dolny pasek z B4.
- **Gotowe, gdy:** Room otwiera gotową bazę i potwierdzają to testy; zakładki się przełączają; gość powstaje raz.

### 2. Słownik ćwiczeń

- **Funkcje:** F-34, F-35 (Informacje), F-94; źródła i licencje.
- **Plansze:** O1, O2, D3, D4, D5, D6, D7, D8, D9, D11, D12.
- **Korekty:**
  - 14 kafelków partii z bazy oraz cardio; można zaznaczyć kilka partii naraz (plansze pokazują jedną);
  - nazwy partii i funkcji z bazy, nie z plansz;
  - filtr partii pokazuje tylko ćwiczenia, w których partia jest główna; kilka partii daje jedną listę alfabetyczną (decyzja z 23.12.2026);
  - wyszukiwarka i filtry są przypięte nad listą; filtry to dwa równe przyciski Material 3 otwierające arkusz, nie pola rozwijane jak na planszach (decyzja z 23.12.2026);
  - kafelek partii pokazuje przybliżony fragment sylwetki (jedno powiększenie dla wszystkich) i wyśrodkowaną nazwę przy dolnej krawędzi; pliki rysunków bez zmian;
  - miniatury ćwiczeń mają przycięte marginesy i są wyśrodkowane; w szczegółach rysunki są duże i przewijane w bok;
  - wiersz listy: rysunek na ciemnym kwadracie, nazwa, pod nią partia (w kolorze) i funkcja, po prawej ⓘ otwierające informacje; treść wyśrodkowana w pionie. Od etapu 3 dotknięcie wiersza wybiera ćwiczenie, a ⓘ zostaje do informacji;
  - partia „Klatka” nazywa się „Klatka piersiowa” (decyzja z 23.12.2026, ustawiane w `baza/buduj_baze_aplikacji.py`);
  - ekran powitalny według planszy A1 (`Main.dc.html`): poświata, logo, „AwareFit” z „Fit” w gradiencie i tekst zachęty, bez przycisków i dopisku o gościu (dojdą w etapie 10); widoczny ok. 1,5 s po systemowym ekranie z logo (dodane 23.12.2026);
  - brak rysunku, instrukcji lub wskazówki opisany jako „brak”;
  - wejście do słownika z zakładki Start, a do źródeł i licencji z menu słownika, dopóki nie ma Ustawień (etap 13).
- **Bez:** „Ostatnio używane” i „Dodaj do treningu” (etap 3), zakładka Historia (6), rekordy (8), wykres (14).
- **Gotowe, gdy:** wyszukiwanie działa bez polskich znaków i wielkich liter; filtr po kilku partiach i funkcji zgadza się z bazą; źródła zawierają rysunki i czcionkę z treścią licencji.

### 3. Pusty trening: serie i zapis

- **Funkcje:** F-33, F-34 (dodawanie), F-36, F-38, F-39, F-41, F-42, F-51, F-52, F-53.
- **Plansze:** D1, D2, D10, D14, D15, D17, D18, F7, F8.
- **Korekty:**
  - tabela serii ma kolumny zależne od trybu 1–7 (plansze pokazują tylko tryb 1);
  - wypełniony jest jeden przycisk: „Zakończ”, a w treningu bez ćwiczeń „Dodaj ćwiczenie”;
  - pustego treningu nie można zapisać: komunikat i tylko odrzucenie;
  - usuwanie serii w sesji (spoza listy, 24.12.2026): przesunięcie w lewo i kosz albo menu pod numerem serii;
  - menu ⋮ na karcie ćwiczenia (z etapu 12, 24.12.2026): zamiana na dowolne ćwiczenie i usunięcie z treningu (część F-47, F-66, F-67);
  - przy próbie startu drugiego treningu: „Wróć do treningu” / „Odrzuć i rozpocznij nowy”.
- **Bez:** „Poprzednio” i przerwa (etap 4), rekordy (8), menu ⋮ w podsumowaniu (11), notatka do ćwiczenia, reszta menu ćwiczenia i kolejność (12).
- **Gotowe, gdy:** da się zapisać trening w każdym używanym trybie; serie bez ✓ znikają; zamknięcie aplikacji w trakcie nie gubi wpisanych danych.

### 4. Liczniki i ciągłość treningu

- **Funkcje:** F-16, F-37, F-58, F-59, F-60, F-61, F-62, F-100; dźwięk, wibracja i powiadomienie na koniec przerwy.
- **Plansze:** B3, M1, M2, M3, M4, M5, M6; „Poprzednio” z D14 i przerwa z D15.
- **Korekty:**
  - liczniki przez wspólny element z cyframi równej szerokości (`zasady_ui.md` 1.3);
  - ±15 s tylko na M4 i jako „Dodaj 15 s przerwy” na M5;
  - „Poprzednio” jest kolumną tak samo w każdym trybie, a znak ± przełącza mały przycisk w polu KG (decyzja z 24.12.2026);
  - o zgodę na powiadomienia pytamy przy pierwszej przerwie.
- **Gotowe, gdy:** po zamknięciu aplikacji czas się zgadza; koniec przerwy słychać przy zablokowanym telefonie; bez zgody na powiadomienia aplikacja działa.

### 5a. Systemy i plany: tworzenie

- **Funkcje:** F-25, F-26, F-27 (bez duplikowania), F-28, F-29, F-30.
- **Plansze:** I1, I2, I3, I4, I5, I6, I7, I8, I9, I10, I11.
- **Korekty:**
  - plan może mieć kilka dni tygodnia albo żadnego, więc zamiast listy z jednym dniem jest siedem kółek ze skrótami dni (`WeekdayPicker`, decyzja z 24.12.2026: wybrane wypełnione `primary`, bez wyróżniania dzisiejszego dnia);
  - przy wyborze systemu jest pozycja „Bez systemu”;
  - to samo ćwiczenie może wystąpić w planie kilka razy.
- **Bez:** balans mięśniowy (etap 8), kolejność ćwiczeń (12), „Duplikuj system” (14).
- **Gotowe, gdy:** system i plan można utworzyć, zmienić i usunąć; edycja planu zmienia istniejące wiersze.

### 5b. Zakładka Trening i trening z planu

- **Funkcje:** F-19, F-20, F-21, F-22, F-23, F-24, F-43, F-44, F-45, F-46, F-48.
- **Plansze:** C1, C2, C3, C4, C5, C6, C7, C8, E1, E2, E3, E4, E6, E7, F5, F6.
- **Korekty:** zakres powtórzeń trzeba zastąpić liczbą, zanim seria zostanie zatwierdzona (W-8).
- **Bez:** rekordy na F5 (etap 8), „Zapisz zmiany w planie” na E6 (12).
- **Gotowe, gdy:** trening z planu ma jego serie, cele i przerwy; usunięcie planu nie zmienia zapisanego treningu.

### 6. Historia i Start

- **Funkcje:** F-09, F-13, F-14, F-15, F-35 (Historia ćwiczenia), F-68, F-69, F-71 (brak treningów), F-73.
- **Plansze:** H1, H2, H3, H4, H5, H9, H10, H11, B1, B4, D13.
- **Korekty:**
  - podsumowanie miesiąca liczone z danych (na planszach się nie zgadza);
  - gdy nie ma planu na dziś, karta „Brak planu na dziś” z przyciskiem pustego treningu;
  - w menu ⋮ na razie tylko „Usuń trening”;
  - karta treningu (uwagi autora, 24.12.2026): partie w kolorze, kafelki czasu, objętości i serii z wyśrodkowanym tekstem, rysunek i partia przy ćwiczeniu, serie na delikatnym niebieskim tle;
  - ekran powitalny: logo w tym samym miejscu i rozmiarze co na ekranie startowym systemu, pulsująca poświata (zwężona i przyciemniona 25.12.2026, bo rozjaśniała cały ekran).
- **Bez:** rekordy (etap 8), passa i wykres na Starcie (9), avatar z panelem „Konto” (10), „Dodaj pomiar” (13), filtry dat, dzwonek i wykres objętości z D13 (14).
- **Gotowe, gdy:** zapisany trening od razu widać w historii; usunięcie pyta; Start pokazuje plan na dziś albo jego brak.

### 7. Sprawdzenie rdzenia

- **Zakres:** bez nowych ekranów. Automatyczny test głównej ścieżki (plan → trening → zapis → historia), przegląd całego kodu, lista kontrolna z `zasady_ui.md` na wszystkich dotychczasowych ekranach.
- **Gotowe, gdy:** test przechodzi, a znalezione błędy są poprawione.

## Poziom 2

### 8. Rekordy i balans

- **Funkcje:** F-32, F-54, F-55, F-56, F-57, F-82, F-83.
- **Plansze:** G1, G2, G3, J5, J6, J12, J13, I13, I14, I15, I16, I17, I18; rekordy na D11, F5 i H1.
- **Korekty:**
  - Z-1: balans to wysuwany panel jak na planszach (decyzja z 24.12.2026); w Treningu otwiera go przycisk obok wyboru systemu, a w edytorze planu ikona w górnym pasku;
  - przycisk folderu z Treningu usunięty; ekran systemu otwiera „Zarządzaj systemem” na liście wyboru systemu (decyzja z 24.12.2026);
  - Z-2: „Nowy rekord” to zwykły snackbar z akcją „Szczegóły”; złoto i puchar w wierszu serii;
  - pierwsze wykonanie ćwiczenia nie jest rekordem (W-5); barki liczą się raz (W-6);
  - plan bez systemu ma tylko „Ten dzień”.
- **Gotowe, gdy:** testy obejmują rekordy w każdym trybie, remis i zmianę starego treningu; balans zgadza się z ręcznym przykładem.

### 9. Progres

- **Funkcje:** F-10, F-11, F-78, F-79, F-80, F-81, F-86; z etapu 14 przeniesione F-70 i F-71 (brak wyników filtra), także dla listy rekordów, oraz wykres postępu z F-35 i ćwiczenie w czasie F-84 (25.12.2026).
- **Plansze:** J1, J2, J3, J4, J9, J10, J11, H6, H7, H8, H12, wykres z D11 i J14 (w informacjach o ćwiczeniu), J7 jako karta w Progresie z wyborem ćwiczenia ze słownika; passa i wykres na B1 i B4.
- **Korekty:**
  - passa liczona w tygodniach: wystarczy jeden trening; bieżący tydzień jej nie zeruje (W-11);
  - kalendarz pokazuje tylko passę w tygodniach, bez passy dni (decyzja z 24.12.2026);
  - wykresy bez gradientu, z podpisaną wartością i opisem dla TalkBacka;
  - objętości na Starcie i w Progresie z tego samego obliczenia.
- **Bez:** zmiana celu tygodniowego (13), do tego czasu cel wynosi 3.
- **Gotowe, gdy:** testy obejmują przełom roku i miesiąca, tydzień od poniedziałku i brak danych.

### 10. Konta i dane gościa

- **Funkcje:** F-01, F-03, F-04, F-05, F-06, F-07, F-08, F-18, F-87, F-88, F-89, F-90.
- **Plansze:** A1, A2, A3, A4, A5, A6, A7, A8, A9, B2, B5, K1, K4, K6, K7, K8, K9, K10.
- **Korekty:**
  - Z-1: panel „Konto” wysuwa się z prawej, jak na planszy B2 (decyzja autora z 25.12.2026);
  - P-2: bez „Usuń dane” na A9; P-5: treść błędu z A3; P-6: „Pozostań zalogowany” działa;
  - P-4: rejestracja jak na A4, resztę danych uzupełnia się w edycji profilu;
  - hasło zapisywane tylko jako skrót z solą;
  - A1 jest już w aplikacji bez przycisków (etap 2): tu dochodzą przyciski i dopisek o gościu;
  - A6 i A7 mają też wiersz „Systemy treningowe”; gdy konto i gość mają trwający trening, nic się nie przenosi, a pytanie wraca przy następnym logowaniu; powtórzona nazwa systemu dostaje „(2)”;
  - po wylogowaniu i po usunięciu konta wraca ekran powitalny; gość, który raz wybrał ten tryb, wchodzi od razu na Start (decyzja autora z 25.12.2026).
- **Dodatkowo (prośby autora z 25.12.2026):** na Starcie dziś jest zawsze na środku paska dni, pasek przewija się 4 tygodnie wstecz i 2 naprzód, a strzałka otwiera kalendarz w Progresie; tło aplikacji z ciemną poświatą.
- **Uwagi autora po etapie (25.12.2026):**
  - pasek dni pokazuje tylko całe kółka;
  - arkusz dnia w kalendarzu rozwija cały trening jak karta w Historii, a „Otwórz w Historii” otwiera go od razu rozwinięty;
  - ekran powitalny: logo z nazwą rusza ze środka w górę, a przyciski wchodzą od dołu; układ liczy się z prawdziwych wysokości i omija pasek nawigacji telefonu (na telefonie z trzema przyciskami dopisek o gościu wchodził pod nie);
  - zdjęcie profilowe konta z aparatu albo galerii, z możliwością usunięcia, w profilu i w „Edytuj profil” (zapisuje się od razu, bez „Zapisz”); gość ma ikonę. Zdjęcie to plik w pamięci aplikacji (`data/photo/ProfilePhotos.kt`), więc baza się nie zmieniła; znika razem z kontem;
  - avatar bez gradientu;
  - potwierdzenie przeniesienia danych (A8) na środku ekranu, z białą fajką w kółku `primaryContainer` zamiast zielonej;
  - „O aplikacji” w panelu „Konto”: wersja, prywatność, źródła i licencje z listą bibliotek, zastrzeżenie o zdrowiu.
- **Bez:** pomiary w profilu i w panelu, pozycja Ustawienia (etap 13).
- **Gotowe, gdy:** testy przenoszenia i usuwania konta przechodzą, także gdy obie strony mają trwający trening; jedno konto nie widzi danych drugiego.

### 11. Edycja zapisanych treningów

- **Funkcje:** F-72, F-74, F-75, F-76, F-77.
- **Plansze:** L1, L2, L3, L4, L5, L6, L7, L8, L9; pełne menu z H9.
- **Korekty:**
  - data i godzina w standardowych oknach Material 3; czas trwania w polach liczbowych, bez ±15 s;
  - edycja w historii nie proponuje zapisu zmian w planie;
  - „Edytuj trening” obejmuje cały trening: dane, ćwiczenia i serie na jednym ekranie, z jednym „Zapisz” (prośba autora z 25.12.2026); „Edytuj serie” i „Dodaj ćwiczenie” z menu zostają jako skróty;
  - serie usuwa się tak jak w trwającym treningu: przesunięcie w lewo odsłania kosz, a bez gestu dotknięcie numeru serii (zamiast kosza w każdym wierszu z L4);
  - ze skrótu w menu dodawane ćwiczenie trafia do treningu dopiero razem z seriami: wybór ćwiczenia otwiera od razu ekran serii, a bez „Zapisz” nic się nie zmienia;
  - usunięcie jedynego ćwiczenia w Historii usuwa cały trening (okno o tym mówi), a w podsumowaniu wraca do trwającego treningu;
  - w podsumowaniu data ma sam początek („Czwartek, 19 listopada 2026 · 17:34”), bo po zmianie daty lub czasu godzina końca z zegara byłaby nieprawdziwa;
  - rekordy w trwającym treningu porównują się z treningami wcześniejszymi według daty, tak jak w Historii.
- **Bez:** zamiana ćwiczenia w menu (etap 12).
- **Gotowe, gdy:** po zmianie serii przeliczają się objętość i rekordy; wyjście bez zapisu pyta.

### 12. Zamiana, pomijanie, notatki, kolejność

- **Funkcje:** F-31, F-40, F-47, F-49, F-50, F-63, F-64, F-65, F-66, F-67; „Zapisz zmiany w planie”.
- **Plansze:** N1, N2, N3, N4, N5, N6, E5, D16, F1, F2, F3, F4, I12; opcja z E6 i zamiana w menu z L2 i L8.
- **Korekty:**
  - zrobione wcześniej (etap 3): arkusz opcji ćwiczenia, usuwanie z treningu, zamiana na dowolne z potwierdzeniem; zostają „podobne” (N1–N4) i pozostałe opcje;
  - Z-4: w pasku sesji tylko notatka i „Zakończ”; kolejność w menu ćwiczenia;
  - oprócz przeciągania są „Przesuń w górę” i „Przesuń w dół”;
  - do planu trafiają tylko zamienione i dodane ćwiczenia; pominięte zostają w planie;
  - notatki do ćwiczeń można zmieniać także w „Edytuj trening”, a usuwa się je tak jak serie: przesunięcie w lewo odsłania kosz (prośba autora z 25.12.2026); to samo musi być dostępne bez gestu: dotknięcie notatki otwiera menu „Edytuj” i „Usuń”;
  - „podobne” to ćwiczenia z co najmniej jedną wspólną funkcją mięśnia, najpierw te z największą liczbą wspólnych; domowe są pod osobnym przyciskiem;
  - „Zapisz zmiany w planie” wybiera się w oknie „Zakończ”, a wykonuje przy „Zapisz trening”; dotyczy ćwiczeń z co najmniej jedną zatwierdzoną serią, a dodane trafiają na koniec planu;
  - przy zamianie zostaje przerwa ustawiona w planie, a bez niej obowiązuje domyślna nowego ćwiczenia;
  - zamiana w historii i w podsumowaniu prowadzi od razu do wpisania serii nowego ćwiczenia, a bez „Zapisz” nic się nie zmienia.
- **Gotowe, gdy:** zamiana z zaliczonymi seriami pyta; pominięcie zostawia zaliczone serie (W-9); historia się nie zmienia.

### 13. Własne ćwiczenia, pomiary, Ustawienia

- **Funkcje:** F-12, F-91, F-92, F-93; własne ćwiczenia i Ustawienia (spoza listy).
- **Plansze:** K2, K3, K5, K11, K12, K13, K14, K15; „Dodaj pomiar” na B1 i B4. Własne ćwiczenie i Ustawienia nie mają plansz: powstają w stylu reszty.
- **Korekty:**
  - pomiary tylko do dodawania i podglądu; data w standardowym oknie;
  - własne ćwiczenie: jedno opcjonalne zdjęcie, po pierwszym użyciu nie można zmienić trybu zapisu serii;
  - Ustawienia (pozycja w panelu „Konto”): cel tygodniowy (1–7), sygnał końca przerwy, powiadomienia; „O aplikacji” ze źródłami i licencjami już jest i ma się tam przenieść, a wejście do źródeł z menu słownika znika;
  - po dodaniu pomiarów i własnych ćwiczeń dopisz je w „Prywatność”.
- **Gotowe, gdy:** własne ćwiczenie działa w treningu, planie i filtrach; tryb 6 sprawdzony; masa ciała liczy się w trybie 5.

## Na końcu

### 14. Poziom 3 i prośby autora

Zakres ustalony z autorem 25.12.2026. Trzy części, każda z osobną akceptacją i commitem. **Wypadły:** duplikowanie systemu (F-27, tylko powiela istniejący) oraz ocena trendu i tabela sesji z F-85 (trend ćwiczenia jest już w Progresie), więc nie ma „Duplikuj system” z I5 ani tabeli z J14–J17. Nowe widoki nie mają plansz: powstają w stylu reszty.

#### 14a. „Jak wykonać”, balans, karta pomiarów

- **Szczegóły ćwiczenia (F-35):** zakładki „Informacje” → „Jak wykonać” → „Historia”. W „Jak wykonać” są rysunki albo zdjęcie, instrukcja i wskazówka; w „Informacje” zostają rekordy, wykres i mięśnie.
- **Balans mięśniowy (F-32):** przycisk w zakładce Trening ma wyraźniejszą ikonę (fioletową obwódkę zastąpił w 14c zwykły przycisk tonalny).
- **Karta pomiarów w Progresie:** okres 3 miesiące, rok albo całość; waga z małą linią trendu, obwody w krótkich wierszach. Porównujemy ostatni pomiar z pierwszym w okresie, a z jednego dnia liczy się ostatni. Zmiana to strzałka i liczba, bez zieleni i czerwieni. Wzrostu nie porównujemy.
- **Własne ćwiczenie (prośba z 25.12.2026):** partię główną i drugorzędne wybiera się tymi samymi kafelkami z sylwetką co w filtrze słownika; barki są tu podzielone na trzy części.
- **Gotowe, gdy:** karta działa bez pomiarów, z jednym i z wieloma; nowy pomiar od razu ją zmienia; instrukcja jest tylko w swojej zakładce.

#### 14b. Powiadomienia i przypomnienie

- **Funkcje:** F-17; przypomnienie o treningu (spoza listy). **Plansze:** dzwonek z B1.
- **Lista pod dzwonkiem na Starcie, z licznikiem nieprzeczytanych:**

| Kiedy | Przykład | Dotknięcie otwiera |
|---|---|---|
| Ukończony trening | „Ukończono: Upper A · 2 nowe rekordy” | podgląd treningu |
| Liczba treningów: 10, 25, 50, 100, potem co 50 | „To Twój 150. trening. Gratulacje!” | podgląd treningu |
| Tygodnie z rzędu: 4, 8, 12, 26, 52 | „12 tygodni z rzędu” | kalendarz w Progresie |
| Cel tygodniowy | „Cel tygodnia osiągnięty: 3 z 3” | kalendarz w Progresie |

- Progi sprzed wprowadzenia powiadomień nie pojawiają się wstecz.
- **Przypomnienie systemowe w dniu planu:** w Ustawieniach przełącznik (domyślnie wyłączony) i godzina (domyślnie 12:00). Przy kilku planach na dany dzień dotyczy planu z wybranego systemu. Nie przychodzi, gdy tego dnia był już trening, trening trwa albo aplikacja jest otwarta. Znika o północy. Działa po ponownym uruchomieniu telefonu, ale gdy telefon był wyłączony o ustawionej godzinie, tego dnia nie przyjdzie.
- **Baza (zgoda autora z 25.12.2026):** trzy nowe pola (motyw wspólny dla telefonu, włącznik przypomnienia, godzina) i wersja 2 z migracją, bez odinstalowania. Najpierw `projekt_bazy.md` i `.sql`.
- **Gotowe, gdy:** po aktualizacji aplikacji dane zostają; to samo zdarzenie nie pojawia się dwa razy.

#### 14c. Jasny motyw

- W Ustawieniach: Ciemny (domyślny), Jasny, Jak w telefonie; wspólny dla wszystkich kont na telefonie.
- Główne przyciski bez zmian. Dolne menu jasne, z zaznaczeniem w kolorze marki. Pola takie jak wybór systemu nieco jaśniejsze.
- Niebieskie napisy i złoto rekordów na jasnym tle ciemniejsze (kontrast 4,5:1). Białe rysunki ćwiczeń przyciemnione.
- Najpierw jasna paleta w `zasady_ui.md` (rozdziały 1.1 i 7).
- **Gotowe, gdy:** każdy ekran obejrzany w obu motywach; `grep` kolorów w ekranach nadal pusty.

### 15. Poprawki i testy (7–10.01)

- **Zakres:** testy, poprawki, dane przykładowe do pokazu, dokumentacja projektowa, próba prezentacji. Bez nowych funkcji poza wybranymi niżej.
- **Decyzje autora po przeglądzie aplikacji (25.12.2026):**
  - **Start:** kolejność „Plan na dziś”, passa, masa ciała, objętość. Zamiast kafli „Ćwiczenia” i „Pomiar” jest karta masy ciała: ostatnia waga, zmiana i przycisk „+”; słownik zostaje w panelu „Konto”. Passa pokazuje cel („2 z 3 treningów”).
  - **Karta planu:** po zapisaniu treningu z dzisiejszego planu „Zrobione dzisiaj”, przycisk „Zobacz trening” i następny plan. W dzień bez planu najbliższy plan z dniem i „Zacznij już dziś”.
  - **Trening:** ekran nie gaśnie, gdy otwarty jest trwający trening (bez wibracji przy serii). Wylogowanie wstrzymuje stoper. Przy czasie ponad 4 godziny podsumowanie prosi o sprawdzenie czasu i niczego nie zmienia samo.
  - **Rekordy:** rekordy jednego ćwiczenia z jednego treningu to jeden wiersz.
  - **Telefon w poziomie:** menu główne z lewej strony (`WideNavigationRail`).
  - **Drobne:** „Nowy system” i „Nowy plan dnia” z obrysem jak filtry; „Godzina przypomnienia” nie łamie się w środku wyrazu przy tekście 200%.
  - **Kod:** szybsze „Poprzednio”, Progres i przypomnienie, liczenie poza głównym wątkiem; cofnięcie zegara nie zatrzymuje przerwy; na Androidzie 12 przypomnienie wraca po przywróceniu zgody na alarmy; wspólne „Cofnij” i „Ponów”, mniejszy `SessionScreen.kt`.
  - **Pokaz:** na kopii danych autora z dorobionymi pomiarami, poza repozytorium. W repozytorium prosta dokumentacja w `README.md`; dokumentacja dla prowadzącego powstanie osobno.
