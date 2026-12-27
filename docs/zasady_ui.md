# AwareFit – zasady wdrażania widoków

Stan na 27.12.2026. Z tego pliku korzystamy przy budowaniu każdego ekranu w Compose. Co ekran robi, mówi `AwareFit_funkcjonalnosci.md`; jak wygląda, mówi plansza w `ekrany/`; **jak go zbudować, mówi ten plik**.

**Gdy plansza i zasada się różnią, wygrywa zasada**, bo ścisły Material 3 jest ważniejszy niż zgodność z planszą (decyzja z 19.12.2026). Gdy różni się *działanie* ekranu, pytamy autora.

**Wariant Material 3:** aktualny. Nowy (Expressive) komponent stosujemy tam, gdzie Google odradza poprzedni, a zamiennik jest stabilny w `material3` 1.5.0. Ozdób Expressive nie dodajemy.

Oznaczenia: bez dopisku = wymóg MD3, WCAG albo decyzja projektu; **[zalecenie]** = nasz wybór, wytyczne tego nie narzucają.

Aplikację piszemy od nowa (decyzja z 23.12.2026), więc zasady nie zakładają żadnego gotowego kodu i obowiązują od pierwszego ekranu.

## 1. Motyw

### 1.1 Kolory

W kodzie ekranu nie ma wartości hex. Kolor pochodzi z `MaterialTheme.colorScheme` albo, gdy MD3 nie ma takiej roli, z `AwareColors`. Pełna lista ról do wpisania w motyw jest w rozdziale 7. Łączymy tylko pary „X” i „onX” ([role](https://m3.material.io/styles/color/roles)).

| Do czego | Rola | Wartość | Kontrast |
|---|---|---|---|
| Tło ekranu | `surface` | `#04050A` | na nim delikatna poświata, rozdział 7 |
| Karty, menu | `surfaceContainer` | `#0D0F19` | czerń z nutą granatu; karta ma obrys |
| Dialogi, karty w arkuszu, pola, menu na karcie | `surfaceContainerHigh` | `#161A29` | |
| Paski: górny i dolny | `AwareColors.surfaceBar` | `#0D0F19` | ten sam kolor co karty (decyzja autora z 24.12.2026); od treści oddziela je linia `outlineVariant`. Dolne menu w zakładkach nie ma własnego koloru (27.12.2026, 2.1). W czterech zakładkach górny pasek dostaje kolor i linię dopiero po przewinięciu (rozdział 7) |
| Główny przycisk (`AwareButton`), zatwierdzona seria, wskaźnik zakładki | `primaryContainer` / `onPrimaryContainer` | `#3939BD` / `#FFFFFF` | 8,42; do karty ok. 2:1, rozpoznawany po napisie |
| Link, nazwa partii, zaznaczenie partii, „Dodaj serię”, wybrana zakładka (napis), słupek ostatniego pełnego okresu | `primary` / `onPrimary` | `#4D8BFF` / `#00163F` | 5,87 na karcie; ten sam kolor mają mięśnie na sylwetkach (`baza/miesnie.py`) |
| Przycisk tonalny, wybrany chip (na karcie planu `planFigure`) | `secondaryContainer` / `onSecondaryContainer` | `#1C2033` / `#E4E5FF` | |
| Tekst główny | `onSurface` | `#F3F3F8` | |
| Tekst pomocniczy, **podpowiedzi w polach**, osie | `onSurfaceVariant` | `#A6A8BC` | |
| Granice kontrolek: pola, chipy, puste kółko serii | `outline` | `#74778F` | |
| Karta planu (Start, Trening) i nagłówek podsumowania miesiąca | `AwareColors.planCard` | `#171A3A` | jedyna wypełniona kolorem karta na ekranie, bez obrysu (27.12.2026) |
| Dzielniki, obrys kart, siatka wykresu | `outlineVariant` | `#20243A` | ozdobne, bez wymogu |
| Błąd i usuwanie | `error` | `#FF6B6B` | 6,32 na karcie |
| Sukces, „w zakresie” | `AwareColors.success` | `#3DDC97` | 9,93 na karcie |
| **Tylko rekord** | `AwareColors.record` | `#F5C451` | 10,77 na karcie |
| „Powyżej zakresu” | `AwareColors.above` | `#E58BE8` | |

Wymagane minimum: tekst 4,5:1, duży tekst, ikony i granice kontrolek 3:1; stany wyłączone są zwolnione ([kontrast](https://m3.material.io/foundations/designing/color-contrast), [stany](https://m3.material.io/foundations/interaction/states/applying-states)).

Kolory z plansz, których **nie przenosimy**:

| Na planszy | Problem | Zamiast tego |
|---|---|---|
| `#5F6A9A`: podpowiedzi w seriach i polach (D14–F7) | 2,64–3,70:1, za mało dla tekstu | `onSurfaceVariant` |
| `#3A4575`: puste kółko zatwierdzania serii | 1,91:1 na karcie, za mało dla kontrolki | `outline` |
| `#7138EB` pod tekstem | 3,07:1 z ciemną liczbą | `primary`; w słupkach wykresu wolno, bo liczba stoi nad słupkiem |
| Gradient na przyciskach, paskach postępu, pierścieniach i dniach passy | decyzja: gradient tylko jako ozdoba | jednolite `primary` |
| `#1B2A5C`, `#2B3A70`, `#17204A` i inne odcienie granatu | niepotrzebne warianty | najbliższa rola z tabeli wyżej |

**Przycisk balansu w zakładce Trening** to zwykły `FilledTonalIconButton` 56 dp (prośba autora z 25.12.2026, zamiast fioletowej obwódki): akcja pomocnicza obok głównego „Rozpocznij”, w tym samym kolorze co „Pusty trening”. Fioletu nie używamy do kontrolek.

Gradient zostaje w dwóch miejscach: tło aplikacji (`Modifier.appBackground()`, rozdział 7; decyzja z 25.12.2026) i logo (także „Fit” w nazwie i poświata na ekranie powitalnym). Karta planu i słupki objętości mają od 27.12.2026 jednolite kolory. Avatar to zdjęcie profilowe, a bez niego litera na jednolitym `primaryContainer` (decyzja z 25.12.2026). Pod górnym paskiem jest linia `outlineVariant`, w zakładkach dopiero po przewinięciu.

**Dwa motywy (25.12.2026, etap 14c, prośba autora).** W Ustawieniach: Ciemny (domyślny), Jasny, Jak w telefonie; wybór jest wspólny dla wszystkich kont na telefonie (`app_state.theme`). Bez kolorów dynamicznych. Wartości w tabeli wyżej są dla ciemnego motywu, jasne są w rozdziale 7. Zasady:

- `AwareFitTheme(isDark)` podstawia obie palety: `MaterialTheme.colorScheme` i `AwareColors`. Ekran nie pyta, który motyw działa;
- `AwareColors` czyta się tylko w funkcji `@Composable`; do `Canvas` i `drawBehind` przekazujemy je w zmiennej;
- pliki rysunków ćwiczeń są białe, a w jasnym motywie przyciemnia je `AwareColors.drawingFilter`. Sylwetki partii mają w plikach neutralne szarości, więc `muscleFilter` daje im odcienie motywu w obu (27.12.2026). Plików nie zmieniamy, a zdjęć użytkownika nie przebarwiamy;
- ikony pasków systemowych, tło okna i ekran startowy ustawia `MainActivity`. Do pierwszej klatki czeka na motyw z bazy, żeby jasna aplikacja nie mignęła na ciemno. Od Androida 12 także ekran startowy systemu ma kolor motywu; na starszych jest zawsze ciemny;
- wygląd powiadomień ustala system.

### 1.2 Kolor nigdy sam

Status to zawsze **ikona + tekst + kolor** ([listy, dostępność](https://m3.material.io/components/lists/accessibility)). Symulacja zaburzeń widzenia barw pokazuje, że to konieczne (różnica ΔE2000; poniżej ok. 10 kolory łatwo pomylić):

| Para | Zwykłe widzenie | Najgorszy przypadek |
|---|---|---|
| „Poniżej” (cyan) i „powyżej” (fioletowy) | 30,5 | **2,3** deuteranopia, 5,4 protanopia |
| Cyan i sukces | 38,8 | **8,0** tritanopia |
| Sukces i błąd | 71,7 | **9,7** deuteranopia |
| Sukces i rekord | 36,3 | 11,3 protanopia |
| Rekord i błąd | 40,3 | 13,7 deuteranopia |

Stałe ikony: „w zakresie” ✓, „poniżej” ↓, „powyżej” ↑, rekord puchar, usuwanie kosz, błąd wykrzyknik w kółku.

### 1.3 Typografia

**Poppins** (decyzja z 23.12.2026) w skali Material 3: `AwareTypography` podmienia tylko czcionkę, a rozmiary, wiersze i wagi są domyślne ([skala](https://m3.material.io/styles/typography/type-scale-tokens)). MD3 dopuszcza własny krój. Używamy wag 400 i 500, pliki są w aplikacji. Nie ustawiamy ręcznie `fontSize` ani `fontWeight`.

Poppins jest szerszy od Roboto, więc każdy ekran sprawdzamy z najdłuższą nazwą i na szerokości 360 dp. Etykieta, która musi zostać w jednym wierszu (dolny pasek, licznik), zmniejsza się przez `autoSize`, zamiast tracić litery.

| Styl | Rozmiar / wiersz / waga | Zastosowanie |
|---|---|---|
| `displayMedium` | 45 / 52 / 400 | czas w minutniku przerwy i stoperze (na planszach 44 i 48) |
| `headlineMedium` | 28 / 36 / 400 | duża liczba w karcie (np. „24,6 t”) |
| `headlineSmall` | 24 / 32 / 400 | tytuł dialogu |
| `titleLarge` | 22 / 28 / 400 | tytuł w górnym pasku, tytuł arkusza, nazwa planu na karcie, liczby w statystykach |
| `titleMedium` | 16 / 24 / 500 | nazwa ćwiczenia, tytuł karty, wpisane wartości serii |
| `titleSmall` | 14 / 20 / 500 | nagłówek sekcji |
| `bodyLarge` | 16 / 24 / 400 | wiersz listy, tekst w polu |
| `bodyMedium` | 14 / 20 / 400 | opis, treść dialogu |
| `bodySmall` | 12 / 16 / 400 | tekst pomocniczy, data, „Poprzednio” |
| `labelLarge` | 14 / 20 / 500 | przycisk, chip |
| `labelMedium` | 12 / 16 / 500 | nagłówek kolumny, zakładka na dole |

Rozmiary 13, 15, 18, 20, 32, 44, 48 px i waga 600 z plansz przechodzą na najbliższy styl. **Liczniki.** Cyfry Poppins mają różną szerokość („1” jest o połowę węższe od „0”) i czcionka nie ma odmiany równej (`tnum`), więc zwykły tekst skakałby co sekundę. Stoper i odliczanie pokazuje wspólny element `TimeText`: każda cyfra stoi w polu o szerokości najszerszej cyfry, a TalkBack czyta całość jako jeden tekst. Kolumny liczb w tabelach wyrównujemy do środka lub do prawej, nie spacjami.

Znaków ✓, ↑ i ↓ nie ma w czcionce: to zawsze ikony, nie litery w tekście.

### 1.4 Kształty i odstępy

- Kształty tylko z `MaterialTheme.shapes`: 4, 8, 12, 16, 20, 28, 32, 48 dp albo pełne ([skala](https://m3.material.io/styles/shape/corner-radius-scale)). Karta 12, karta planu 28 (`extraLarge`), pole serii 8, dialog i góra arkusza 28, przycisk pełny. Wartości 10, 14, 18 i 24 px z plansz zaokrąglamy do skali.
- Margines ekranu 16 dp. Padding karty 16 dp ([karty](https://m3.material.io/components/cards/specs)). Między kartami i przyciskami w pionie 12 dp. W grupie chipów lub przycisków 8 dp.
- Odstępy są wielokrotnością 4 dp i liczą się od tego, co widać. Przycisk 40 dp ma cel dotyku 48 dp, a sam tekst przycisku jeszcze większy zapas, więc niewidoczna część wchodzi na odstęp (`Modifier.overlap`); cel dotyku zostaje cały.
- Karta planu (`PlanSurface`): brzeg 20 dp, części co 16 dp, wiersze w części co 4 dp. „Dodaj serię” (`AddSetButton`) 16 dp od tabeli i od brzegu karty.
- `TextButton` przy prawej krawędzi kończy się równo z treścią (`Modifier.alignTextToEnd`); od tekstu 130% stoi pod nagłówkiem, więc zostaje na miejscu.
- Między polami formularza min. 20 dp ([pola](https://m3.material.io/components/text-fields/guidelines)).
- Głębię dają odcienie powierzchni, nie cienie ([elewacja](https://m3.material.io/styles/elevation/applying-elevation)).

Świadome odstępstwo: MD3 podaje między kartami najwyżej 8 dp, projekt ma 12 dp (decyzja autora).

## 2. Komponenty

„OptIn” oznacza, że element wymaga `@OptIn(ExperimentalMaterial3Api::class)`. Reszta jest w 1.5.0 stabilna.

### 2.1 Szkielet i nawigacja

| Element | Czym zbudować | Zasady |
|---|---|---|
| Ekran | wspólny `AwareScaffold` (`Scaffold` z tłem aplikacji) | `innerPadding` zawsze użyty; treść przewijana |
| Ekran z akcjami przy dolnej krawędzi | wspólny `FooterScreen` | Gdy brakuje miejsca, całość się przewija; między przyciskami widać 12 dp (`buttonSpacing()`) |
| Górny pasek | `AwareTopBar` (`TopAppBar`) | Na 4 ekranach głównych avatar po lewej, dzwonek po prawej, bez logo (decyzja autora z 26.12.2026). Na Starcie zamiast tytułu powitanie z podtytułem (`StartTopBar`). Pod paskiem linia `outlineVariant`; w zakładkach na górze treści pasek nie ma koloru ani linii (`isSolid`, `ScrolledEffect`). Tytuł jednowierszowy, najwyżej 2 akcje ([app bar](https://m3.material.io/components/app-bars/guidelines)). Strzałka = cofnij, ✕ = porzuć edycję |
| Dolny pasek | `ShortNavigationBar` + `ShortNavigationBarItem` | Zastępuje `NavigationBar`, który jest „no longer recommended” ([specs](https://m3.material.io/components/navigation-bar/specs)). Aktywna ikona wypełniona, pozostałe konturowe; etykieta zawsze, bez zawijania. **Napis wybranej zakładki** to `primary` w wadze 500, pozostałych `onSurfaceVariant` w wadze 400. Jedyne miejsce, gdzie ustawiamy `fontWeight` ręcznie. Pasek tylko na 4 ekranach głównych. **Leży prosto na tle, bez koloru i linii,** a ostatnie 16 dp treści nad nim zanika (`fadedBottom`; decyzja autora z 27.12.2026). Pływający pasek autor odrzucił: MD3 nie ma go jako zamiennika dolnego menu. Gdy okno jest niższe niż 480 dp i szersze niż 600 dp (telefon w poziomie), menu przechodzi na lewą stronę jako `WideNavigationRail` (25.12.2026) |
| Menu na ekranie od 600 dp szerokości | `WideNavigationRail` z lewej strony | Tablet i telefon w poziomie (26.12.2026) |
| Szerokość treści | `AwareScaffold`: najwyżej 840 dp, na środku; dolne paski mają pełne tło, a ich przyciski `Modifier.contentWidth()` | Na tablecie karty i pola się nie rozciągają (26.12.2026) |
| Trwający trening | `keepScreenOn` na ekranie treningu | Ekran nie gaśnie, dopóki trening jest otwarty i nie jest wstrzymany (25.12.2026) |
| Baner sesji | karta nad dolnym paskiem, w `bottomBar` | Dzięki temu nie zasłania końca listy |
| Zakładki w ekranie | `PrimaryTabRow`; niżej w treści `SecondaryTabRow` | Dla powiązanych treści, etykieta krótka ([tabs](https://m3.material.io/components/tabs/guidelines)). Trzy zakładki szczegółów ćwiczenia przy tekście od 130% się przewijają (`PrimaryScrollableTabRow`) |
| Plakietka powiadomień | `BadgedBox` + `Badge` | Domyślne kolory; licznik także w opisie ikony ([badges](https://m3.material.io/components/badges/guidelines)) |

### 2.2 Akcje

| Element | Czym zbudować | Zasady |
|---|---|---|
| Główna akcja | `Button` | Najlepiej **jedna** wypełniona na ekran; etykieta 1–3 słowa, bez zawijania ([przyciski](https://m3.material.io/components/buttons/guidelines)) |
| Druga w kolejności | `FilledTonalButton` | „Dodaj serię”, „Pusty trening” w zakładce Trening |
| Mało ważna, w dialogu | `TextButton` | „Pusty trening” na Starcie, w karcie planu pod „Rozpocznij” (27.12.2026) |
| Mały przycisk w karcie („Przerwa 02:00”, „Notatka”, „Funkcje 2/3”) | `OutlinedButton` albo `FilledTonalButton` w rozmiarze XS (`ButtonDefaults.ExtraSmallContainerHeight`, 32 dp) | To akcje, nie chipy: `AssistChip` jest odradzany na rzecz przycisku XS ([chipy](https://m3.material.io/components/chips/specs)) |
| Zakładanie planów („Nowy system”, „Nowy plan dnia”) | `OutlinedButton` z obrysem `outline` | Domyślny `outlineVariant` był w jasnym motywie prawie niewidoczny (25.12.2026) |
| Ikona | `IconButton` | Domyślny rozmiar, bez `Modifier.size(40.dp)`; cel 48 dp ([ikony](https://m3.material.io/components/icon-buttons/accessibility)) |
| Przełącznik 2–4 widoków i okresu (1RM / Ciężar / Objętość, 7 / 30 dni, 4 / 8 / 12 tyg. / Rok) | wspólny `ViewToggle`: połączona grupa przycisków MD3 (`ButtonGroupDefaults.connected…Shapes`, 40 dp, cel dotyku 48 dp; 27.12.2026), wybrany w pełni zaokrąglony, wybrany różni się kolorem | Równe przyciski co 8 dp na całą szerokość (decyzja autora z 25.12.2026) |
| Filtr listy (rodzaj rekordu) | `FilterChip` z ikoną ✓ po zaznaczeniu | Do 20 znaków, odstęp 8 dp ([chipy](https://m3.material.io/components/chips/guidelines)) |
| Zaznaczanie kilku z listy (dostępne talerze) | `AwareFilterChip` w `FlowRow` pod nagłówkiem `titleSmall` | Odstęp 8 dp; pełna nazwa z jednostką dla czytnika |
| Skrót dla edytowanego pola (Talerze) | mały `FilledTonalButton` na pasku `surfaceContainerHigh` nad klawiaturą | Pasek ma własne miejsce, więc nie zasłania pola ani ✓; znika razem z klawiaturą |
| Dni tygodnia planu | wspólny `WeekdayPicker`: siedem kółek z obrysem `outline`, wybrane wypełnione `primary` | Wygląd jak dni w kalendarzu Material 3; od tekstu 130% dwa rzędy (decyzja z 24.12.2026) |
| Najważniejsze liczby ekranu (balans, podsumowania, „Konto”) | wspólny `StatPanel`: `surfaceContainerHigh`, róg `largeIncreased`, jedna duża liczba `displaySmall` i do trzech mniejszych obok, z paskiem, gdy to część całości; przy tekście od 130% jedna pod drugą | Jeden na ekran, bo ma wyróżniać (decyzja autora z 27.12.2026). Złota może być tylko liczba rekordów |
| Liczby z podpisem (czas, objętość, serie) | wspólne `Stats` i `StatGrid`: bez ramek, liczba `titleLarge`, podpis `bodySmall`, do lewej; przy tekście od 130% jedna pod drugą | Od 27.12.2026 bez kafelków. W Progresie i w Historii liczby są w zdaniu albo jedna jest duża |
| Etykieta bez akcji („Dziś”, „Czwartek”, „Pusty trening”) | tekst na `Surface` z `secondaryContainer` | Bez obrysu, żeby nie wyglądała na chip |

Jedna wypełniona akcja w trwającym treningu **[zalecenie]**: „Zakończ” wypełniony jasnym `primary` (zwykły `Button`, nie `AwareButton`), „Dodaj ćwiczenie” tonalny (24.12.2026). W pustym treningu bez ćwiczeń odwrotnie. Dopóki jest co robić, główny przycisk prowadzi dalej.

### 2.3 Treść

| Element | Czym zbudować | Zasady |
|---|---|---|
| Karta | w kolorze planu `PlanSurface` (plan, trwający i ukończony trening) i otwarte ćwiczenie `ExerciseItem`; z obrysem `AwareCard` | Karta tylko dla najważniejszej rzeczy na ekranie albo osobnego tematu. Listy i sekcje stoją na tle (`AwareSection`), rozdzielone `HorizontalDivider`. Drugorzędne przyciski na karcie planu dostają widoczne kolory z `PlanCardTheme` ([karty](https://m3.material.io/components/cards/guidelines)) |
| Kafelek z wykresem (Start) | wypełniony, bez obrysu, `surfaceContainerHigh`, róg `largeIncreased` | Tylko objętość i waga; przy tekście od 130% jeden pod drugim |
| Rodzaj rekordu | wspólny `RecordTypeBadge`: ikona i nazwa w `record` na tle `record` 14% | Obok wyniku; ikona różni rodzaje w tych samych jednostkach |
| Notatka | zwykły tekst `bodyMedium` w `onSurfaceVariant`, do edycji z ikoną (`EditableNote`) | Bez własnego tła, żeby nie wychodziła przed tytuł. 12 dp do sąsiadów: cel dotyku 48 dp wchodzi na odstępy |
| Wyjaśnienie na końcu ekranu | wspólny `InfoNote`: ikona i `bodyMedium` w `onSurfaceVariant` | Bez karty (27.12.2026) |
| Jak mierzyć | `MeasurementGuideSheet`: sylwetka z przodu, taśma w `primary`, nazwy obok i opisy pod spodem | Nazwy przy dużym tekście się zmniejszają, bo te same są w opisach |
| Część ekranu bez karty | wspólny `AwareSection`: treść prosto na tle, margines 8 dp, między częściami linia `outlineVariant` | Progres, dół Startu, Ustawienia, „O aplikacji”, źródła, informacje o ćwiczeniu, widok systemu (decyzja autora z 27.12.2026): karta ma wyróżniać, a nie otaczać wszystko |
| Karta planu | wspólne `PlanSurface` i `PlanHeader`: `planCard`, róg 28 dp, nazwa `headlineMedium`, z prawej sylwetka z partiami planu | Start i Trening (27.12.2026). Sylwetka pokazuje samą górę albo sam dół ciała, jeśli tylko tam są partie. Wiersze tekstu co 4 dp; sylwetka całego ciała rośnie do ich wysokości (100–148 dp). Od tekstu 130% zamiast niej są nazwy partii. W treningu bez planu sylwetka jest cała i na początku pusta, a partie dochodzą z ćwiczeniami (`isFilling`) |
| Mała sylwetka | wspólny `MuscleFigures`: partie w `primary`, reszta ciała w `planFigure` (na karcie planu) albo `figure` (na tle) | Czytnik dostaje nazwy partii |
| Trening w Historii | `WorkoutRow`: dzień jak kartka z kalendarza (`surfaceContainerHigh`), nazwa, partie szarym tekstem, wyniki z ikonami, z prawej sylwetka 88 dp. Rozwinięty zaczyna się od `PlanSurface` z datą, nazwą, sylwetką, wynikami i notatką, a serie leżą pod nią na tle | Lista z liniami zamiast kart (decyzja autora z 27.12.2026) |
| Nagłówek miesiąca w Historii | `MonthHeaderWithBars`: nazwa `titleLarge`, suma pod nią, z prawej słupki objętości kolejnych treningów | Słupki od 3 treningów, tylko ozdoba dla czytnika; znikają od tekstu 130% |
| Lista | `SegmentedListItem` z `ListItemDefaults.segmentedShapes` i odstępem `SegmentedGap` | Bez dzielników. Strony Google podają sprzecznie, czy zwykły `ListItem` jest odradzany ([overview](https://m3.material.io/components/lists/overview), [specs](https://m3.material.io/components/lists/specs)); bierzemy nowszy. Ikona w wierszu ma sens tylko wtedy, gdy robi coś innego niż dotknięcie wiersza |
| Zaznaczony wiersz | kolor **i** ikona ✓, radio albo checkbox | |
| Tabela serii | własny komponent, rozdział 3 | |
| Kalendarz passy | własny komponent | Dzień to jeden przycisk 48 dp z pełnym opisem („12 listopada, trening, rekord”) |
| Wykres | `Canvas` | Rozdział 2.6 |
| Obraz ćwiczenia | `AsyncImage`, miniatura: wspólny `ExerciseThumbnail`; w zakładce „Jak wykonać” `ExerciseDrawings` (`HorizontalPager`) | W „Jak wykonać” dwa rysunki, pierwszy i ostatni z bazy, po jednym na stronie, ze strzałką i kropkami; środkowy ma grubszą kreskę i go nie pokazujemy (25.12.2026). Opis „Rysunek: nazwa”. Dotknięcie miniatury na każdym ekranie otwiera informacje o ćwiczeniu, więc ma ona opis „Informacje: nazwa” (25.12.2026). W sesji miniatura (64 dp) jest tylko na otwartej karcie, zwinięta pokazuje sam znak ukończenia; pod nazwą na otwartej karcie jest partia główna w `primary` (decyzje autora, 24.12.2026) |

### 2.4 Wprowadzanie danych

| Element | Czym zbudować | Zasady |
|---|---|---|
| Pole | wspólny `AwareTextField`: wypełnione pole Material 3 (`surfaceContainerHigh`, etykieta w środku) z rogami 16 dp i obrysem `outline`, aktywne 2 dp `primary`; tekst z limitem: `CountedTextField` | Wybór autora z 24.12.2026 zamiast `OutlinedTextField`; licznik znaków dopiero od 80% limitu. Jeden wariant w całej aplikacji; jednostka w `suffix`; etykieta nie znika, `placeholder` jej nie zastępuje |
| Lista rozwijana | `ExposedDropdownMenuBox` | System treningowy, dzień tygodnia |
| Wyszukiwanie | `SearchBarDefaults.InputField` w pasku pod tytułem (jedna z trzech wersji jest stabilna, pozostałe OptIn) | Kontener pełny, tło i obrys jak w polach (`surfaceContainerHigh`, `outline`, aktywne 2 dp `primary`; 25.12.2026), ikona lupy, „Wyczyść” po wpisaniu ([search](https://m3.material.io/components/search/guidelines)) |
| Filtr listy (partia, funkcja) | Dwa przyciski obok siebie (`weight(1f)`), wspólny `FilterButton`: `OutlinedButton` z tłem `surfaceContainerHigh` i obrysem `outline` jak pola (wyłączony: `outlineVariant`; 25.12.2026), po wyborze `FilledTonalButton`, ikona rozwijania; otwierają `ModalBottomSheet` | Zamiast pól rozwijanych i chipów (decyzja z 23.12.2026). Zawsze oba, tej samej szerokości; niedostępny wyłączony. Długa nazwa kończy się wielokropkiem, kilka wartości to „Partie: 3”. Pełne zaokrąglenie jak w wyszukiwarce. Wyszukiwarka i przyciski są przypięte nad listą |
| Ćwiczenia domowe | `FilledTonalIconToggleButton` z domkiem po prawej od przycisków filtrów, domyślnie włączony (przekreślony domek), podpowiedź „Ukryj domowe” | Decyzja z 24.12.2026. Gdy pasują tylko domowe, pusty stan daje „Pokaż domowe (n)” |
| Data | `DatePickerDialog` | |
| Filtr miesiąca i dat nad listą | wspólny `PeriodFilterBar`: dwa równe przyciski jak w słowniku i ✕ po wybraniu | Historia i Rekordy (25.12.2026); wybór jednego zastępuje drugi |
| Data wpisywana z klawiatury | wspólny `DateField` (`AwareTextField`), kropki wstawiają się same | Zamiast pól wbudowanych w kalendarz (25.12.2026) |
| Zakres dat | `DateRangePicker` na pełnym ekranie | Kropek z treningami (H7) nie robimy: standardowe okno ich nie ma, a decyzja mówi o standardowym |
| Godzina rozpoczęcia | `TimePickerDialog`, tryb 24 h | |
| Czas trwania, własna przerwa | pola liczbowe godz. / min / s | To nie godzina: MD3 odradza tarczę do wartości stopera ([time pickers](https://m3.material.io/components/time-pickers/guidelines)) |
| Checkbox, radio, przełącznik | wiersz z `toggleable` / `selectable`, kontrolka z `onClick = null` | Klikalny cały wiersz ([api defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults)) |

### 2.5 Warstwy

| Element | Kiedy | Zasady |
|---|---|---|
| Dialog `AlertDialog` | Decyzja, której nie wolno przeoczyć | Najwyżej 2 akcje, potwierdzająca przy krawędzi ([dialogi](https://m3.material.io/components/dialogs/guidelines)) |
| Arkusz `ModalBottomSheet` (OptIn) | Lista akcji z opisami, szczegóły, wybór | Domyślne tło i uchwyt; treść bez kart, sekcje z liniami, margines 24 dp jak w nagłówku. Otwiera się najwyżej do połowy ekranu, dalej przeciągnięciem ([arkusze](https://m3.material.io/components/bottom-sheets/guidelines)). Na pełnej wysokości przycisk ✕ |
| Boczny arkusz `SideSheet` | Balans mięśniowy, „Konto” | Decyzja autora, 24.12.2026. Własny komponent, bo `material3` 1.5.0 go nie ma: od strony przycisku, który go otwiera (balans z prawej, „Konto” z lewej), do 400 dp, zostaje co najmniej 48 dp ekranu, tło `surfaceContainerLow`, rogi od strony ekranu 16 dp. Zamyka go ✕, gest w stronę krawędzi, dotknięcie obok i wstecz |
| Opcje ćwiczenia w sesji (⋮ w prawym górnym rogu karty) | `ModalBottomSheet` z listą akcji | Decyzja autora, 24.12.2026. Usuwanie na końcu, w `error`, zawsze z pytaniem; zamiana pyta tylko przy zatwierdzonych seriach |
| Menu `DropdownMenuPopup` + `DropdownMenuGroup` | Do ok. 5 krótkich akcji pod ⋮ | Akcja niszcząca na końcu, w osobnej grupie. Akcję chwilowo niedostępną wyłączamy, nie ukrywamy ([menu](https://m3.material.io/components/menus/guidelines)) |
| Snackbar | Potwierdzenie, które można przeoczyć | Do 2 wierszy, jedna akcja, bez ikon i ozdobnego tekstu, kolory domyślne ([snackbar](https://m3.material.io/components/snackbar/guidelines)) |

Świadome odstępstwo: arkusz z przyciskiem zatwierdzającym na dole (np. wybór partii) otwieramy od razu w pełnej wysokości (`skipPartiallyExpanded = true`), żeby przycisk był widoczny.

Jeśli zawartość arkusza nie mieści się na pełnej wysokości albo prowadzi dalej, robimy zwykły ekran.

### 2.6 Wykresy

MD3 nie opisuje wykresów, więc to **[zalecenie]** oparte na kontraście i zasadzie „kolor nigdy sam”.

- Słupki objętości (decyzja autora z 27.12.2026): zwykłe w `AwareColors.bar`, ostatni pełny okres w `primary`, a trwający ma sam obrys `primary` i podpis „trwa”. Bez osi i siatki; wartość stoi nad dwoma ostatnimi i nad dotkniętym. Linia `primary`.
- Nad wykresem objętości stoi duża liczba ostatniego pełnego okresu ze zmianą, a przełącznik okresu jest pod wykresem (27.12.2026).
- Postęp w ćwiczeniu: wspólny `ProgressChart`, najlepszy wynik z każdego z 8 ostatnich treningów, wartość nad każdym punktem; przełącznik pokazuje tylko te wyniki, które ćwiczenie ma.
- Wykres w ćwiczeniu: siatka `outlineVariant`, podpisy osi `bodySmall` w `onSurfaceVariant`. Najwyżej 4 linie poziome.
- Oś objętości zaczyna się od zera. Oś 1RM i ciężaru może nie, ale skala jest podpisana.
- Podpisy nie wychodzą poza kartę: ostatni jest wyrównany do prawej. Na planszy B1 „12,4” i „16.11” są ucięte.
- Wartości i podpisy, które by na siebie weszły, znikają; pierwszeństwo ma dotknięty słupek, potem dwa ostatnie. Cel dotyku sięga całej wysokości wykresu.
- Dla TalkBacka cały wykres ma jeden opis z sensem, np. „Objętość tygodniowa, 8 tygodni. Ostatni tydzień 12,4 tony, najwyższy 12,6 tony”.
- Mniej niż 2 punkty: tekst zamiast wykresu (J10).
- Karta pomiarów (25.12.2026): waga ma małą linię `TrendLine` bez osi, bo skalę dają wpisane wartości i daty na obu końcach; odstępy między punktami są takie jak między datami. Obwody to wiersze z samą kreską, wartością i zmianą. Zmiana ma strzałkę w `onSurfaceVariant`: wzrost nie jest z góry dobry ani zły.

## 3. Tabela serii

Najważniejszy i najczęściej używany element, ten sam w sesji, planie, podsumowaniu i historii. Jeden komponent `SetTable` z trybami: edycja, plan, odczyt.

- **Kolumny wynikają z trybu ćwiczenia** (1–7), nigdy nie są wpisane na stałe:

| Tryb | Kolumny wartości |
|---|---|
| 1 | KG, Powt. |
| 2 | Powt. |
| 3 | Czas |
| 4 | Dystans, KG |
| 5 | ± KG (dodatek lub asysta), Powt. |
| 6 | Czas, KG |
| 7 | Dystans, Czas |

- **Do odczytu** (Historia, arkusz dnia, podsumowanie, historia ćwiczenia; 27.12.2026): bez linii i tła, wiersze 32 dp, środki kolumn w równych odstępach (`ReadRow`): numer pod rysunkiem ćwiczenia, ostatnia kolumna pod jego menu. Ćwiczenia rozdziela sam odstęp.
- W sesji przed wartościami są „Seria” i „Poprzednio”, za nimi RIR i ✓. Przy ćwiczeniach cardio nie ma kolumny RIR (decyzja autora, 24.12.2026).
- W trybie 5 znak przełącza mały przycisk „+” / „−” wewnątrz pola KG, 30 × 48 dp (decyzja autora, 24.12.2026; wyjątek od celu 48 × 48 dp).
- Wiersz ma min. 48 dp wysokości, a każde pole 48 dp celu dotyku. Szerokości kolumn przez `weight`, nie w dp.
- Pole: tło `surfaceContainerHigh`, obrys 1 dp `outline`, aktywne 2 dp `primary`. Bez obrysu pole ma tylko 1,1–1,2:1 do karty i nie widać, że da się je edytować.
- **Podpowiedź a wpisana wartość:** podpowiedź `bodyLarge` w `onSurfaceVariant`, wpisana `titleMedium` w `onSurface`. Różnią się wagą i kolorem. Puste pole ma podpowiedź także bez historii ćwiczenia: „0”, przy czasie „0:00”, przy RIR „–” (0 w RIR to prawdziwa wartość).
- Klawiatura `KeyboardType.Decimal` dla ciężaru i dystansu, `Number` dla powtórzeń i RIR; „Dalej” przechodzi do następnego pola. Przyjmujemy przecinek i kropkę, pokazujemy przecinek. Wejście w pole zaznacza całą wartość.
- ✓ to `OutlinedIconToggleButton` z rolą checkboxa i ikoną fajki w obu stanach: niezatwierdzony z obrysem `outline` i ikoną `onSurfaceVariant`, zatwierdzony wypełniony `primaryContainer`. Można go cofnąć.
- Seria z rekordem: puchar zamiast numeru, wartość w `record`, w opisie słowo „rekord”.
- **Usuwanie serii** w sesji (24.12.2026): przesunięcie wiersza w lewo odsłania kosz (`errorContainer`), dopiero jego dotknięcie usuwa serię. To samo jest w menu po dotknięciu numeru serii, bo gest nie może być jedyną drogą; bez strzałki przy numerze (decyzja autora) ([listy](https://m3.material.io/components/lists/accessibility)).
- **TalkBack:** pole czyta „Seria 2, ciężar w kilogramach, 32,5”, przycisk „Zatwierdź serię 2”. Nagłówki kolumn nie wystarczą.
- **Edycja serii w zapisanym treningu** (L4, etap 11): wszystkie serie mają pola, bez „Poprzednio” i ✓. Usuwanie działa jak w sesji (przesunięcie w lewo albo menu numeru serii), bez pytania, ale ze snackbarem „Cofnij”, bo zmiany i tak czekają na „Zapisz”. Niewypełnione pole ma czerwony obrys i komunikat pod wierszem.
- **Wąski ekran:** „Poprzednio” jest kolumną także na 360 dp, w jednym wierszu („72,5kg × 7”); pod serię schodzi dopiero poniżej ok. 350 dp (25.12.2026, po próbie na telefonie autora).
- **Duży tekst:** od skali ok. 1,5 „Poprzednio” schodzi do drugiego wiersza pod serią. Tabeli nie przewijamy w poziomie.

## 4. Wzorce zachowania

**Usuwanie i odrzucanie**
- Zawsze dialog; wyjątkiem jest pojedyncza seria w trwającym treningu, bo jej usunięcie i tak wymaga dwóch kroków. Tytuł to pytanie z nazwą rzeczy („Usunąć trening?”), treść mówi, co zniknie, a co zostanie, przyciski to „Anuluj” i konkretny czasownik („Usuń”), nigdy „Tak” / „OK”.
- Czasownik niszczący ma kolor `error`. Dwóch różnych akcji niszczących nie dajemy w jednym dialogu.
- Pojedyncza seria w edycji: bez dialogu, ze snackbarem „Usunięto serię” i akcją „Cofnij” **[zalecenie]**.

**Formularze i błędy**
- Błąd pokazujemy po opuszczeniu pola lub próbie zapisu, nie w trakcie pierwszego wpisywania **[zalecenie]**.
- Tekst błędu zastępuje pomocniczy, mówi, jak poprawić, i ma ikonę ([pola](https://m3.material.io/components/text-fields/guidelines)). W kodzie: `isError` oraz `supportingText`.
- „Zapisz” jest nieaktywny tylko wtedy, gdy nic nie zmieniono. Gdy są błędy, działa i przenosi do pierwszego z nich **[zalecenie]**. Na K7 jest wyłączony i nie wyjaśnia dlaczego.
- Pola wymagane są oznaczone. Dane formularza przeżywają obrót ekranu (`rememberSaveable` albo ViewModel).

**Wstecz**
- Gest i strzałka robią to samo. Przy niezapisanych zmianach `BackHandler` pokazuje dialog; bez zmian wychodzimy od razu.
- Kolejność: zamknij klawiaturę, potem arkusz lub menu, potem ekran. Komponenty M3 same obsługują podgląd cofania ([gesty](https://m3.material.io/foundations/interaction/gestures)).
- Wstecz w trwającym treningu nie kończy go: wraca do aplikacji z banerem.

**Ładowanie**
- Baza jest lokalna, więc zwykle bez wskaźnika. Do 200 ms nic, dłużej jeden wskaźnik na cały obszar ([postęp](https://m3.material.io/components/progress-indicators/guidelines)).
- W trakcie ładowania nie pokazujemy stanu pustego.

**Stany puste**
- Ikona, krótki tytuł, jedno zdanie, co zrobić, i przycisk. „Jeszcze nic nie ma” i „nic nie pasuje do filtra” to dwa różne stany; drugi ma „Wyczyść filtry”.

**Klawiatura**
- Ekran z polami: `Modifier.imePadding()` na przewijanej treści ([klawiatura](https://developer.android.com/develop/ui/compose/system/keyboard-animations)). Aktywne pole i przycisk zapisu muszą być widoczne.

**Zmiana kolejności**
- Uchwyt do przeciągania **oraz** „Przesuń w górę” i „Przesuń w dół” w menu wiersza, także jako `customActions` dla TalkBacka. Każde przeciąganie musi mieć alternatywę ([arkusze, dragging](https://m3.material.io/components/bottom-sheets/accessibility), ta sama zasada).

**Liczniki**
- Czas liczymy ze znaczników, ekran go tylko odświeża. TalkBack nie czyta każdej sekundy: bez `liveRegion` na liczniku, za to „Koniec przerwy” ogłaszamy raz (`LiveRegionMode.Polite`).
- ±15 s tylko w minutniku przerwy (M4) i jako „Dodaj 15 s przerwy” (M5).

**Ruch**
- Domyślne animacje komponentów i `MotionScheme.standard()`, przeznaczony dla aplikacji użytkowych ([motion](https://m3.material.io/styles/motion/overview/how-it-works)). Własnych animacji nie dodajemy, poza trzema (26.12.2026), wszystkie w tempie `MaterialTheme.motionScheme`:
  - przejście między ekranami: nowy wchodzi z prawej, cofnięty tam wraca, obydwa z przenikaniem (`ui/navigation/Transitions.kt`; domyślne przenikanie biblioteki trwa 700 ms);
  - zakładki tylko się przenikają, bo są równorzędne;
  - karta, którą się rozwija, płynnie zmienia wysokość: `ExerciseItem` albo `Modifier.animateHeight()`.

## 5. Dostępność i teksty

**Dostępność**
- Każdy cel dotyku min. 48 × 48 dp, także ikony w tabeli i linki „Dodaj ćwiczenie”, „Odrzuć trening” (na planszach miewają 20 dp). Domyślne komponenty robią to same, o ile nie narzucimy mniejszego rozmiaru.
- Ekran działa przy tekście 200% ([skalowanie](https://m3.material.io/foundations/writing/text-resizing)): wysokości przez `heightIn(min = …)`, nigdy `height` na elemencie z tekstem; przyciski obok siebie w `FlowRow`; długie nazwy zawijamy do 2 wierszy. Duży licznik czasu zmniejsza się, gdy się nie mieści (`autoSize`).
- Ikona z akcją ma opis czynności („Usuń serię 2”); ikona obok tekstu ma `null`.
- Nagłówki sekcji: `semantics { heading() }`. Karta czytana jako całość: `semantics(mergeDescendants = true)`.
- Własne kontrolki mają `role` i stan ([semantyka](https://developer.android.com/develop/ui/compose/accessibility/semantics)).

**Teksty**
- Tylko w `strings.xml`, liczba mnoga przez `plurals` („1 seria, 2 serie, 5 serii”).
- Zwracamy się przez „Ty”, unikamy form zależnych od płci: „Wpisz to, co znasz”, nie „co zmierzyłeś” (K11).
- Nagłówki, etykiety i przyciski bez kropki; kropka dopiero przy kilku zdaniach ([interpunkcja](https://m3.material.io/foundations/content-design/style-guide/grammar-and-punctuation); przewodnik dotyczy angielskiego).
- Przyciski bez wielokropka, wykrzyknik tylko przy rekordzie. Tylko pierwsza litera wielka.
- Liczby po polsku: przecinek dziesiętny, twarda spacja w tysiącach i przed jednostką („8 606 kg”). Brak wartości to „–”, z opisem „brak”.
- „System treningowy”, nie „grupa”. Nazwy partii i funkcji z bazy.

## 6. Lista kontrolna ekranu

**Przed kodem**
1. Przeczytane numery F-xx i reguły działania dla tego ekranu.
2. Plansza obejrzana pod kątem błędów: ucięte teksty, niespójne dane, brakujące stany. Wątpliwości do autora.
3. Wypisane stany: pusty, brak wyników, błąd, długie nazwy, z sesją i bez.
4. Wybrane komponenty z rozdziału 2; każdy własny komponent ma powód.

**Po kodzie**
5. Brak `Color(0x…)`, `fontSize`, `RoundedCornerShape(…)` i tekstów wpisanych w kod ekranu.
6. Jeden wypełniony przycisk; najwyżej dwie akcje w pasku i w dialogu.
7. Cele 48 dp; status ma ikonę i tekst; granice kontrolek w `outline`.
8. Emulator: tekst 200%, najdłuższa nazwa ćwiczenia, otwarta klawiatura, wąski ekran 360 dp.
9. TalkBack: kolejność ma sens, każda ikona z akcją ma nazwę.
10. Wstecz, obrót ekranu i powrót do aplikacji nie gubią danych.

Szybkie sprawdzenie punktu 5 (w katalogu głównym projektu):

```powershell
Get-ChildItem android\app\src\main\java -Recurse -Filter *.kt | Where-Object FullName -notmatch 'ui\\theme' | Select-String 'Color\(0x|fontSize|RoundedCornerShape\(|Text\("'
```

Wynik trzeba przejrzeć: np. `Text("${index + 1}. $step")` jest w porządku, bo nie zawiera tekstu interfejsu.

## 7. Pełna paleta motywu

### Ciemny motyw

Przyjęty 24.12.2026 (wybór autora, „czerń granatowa”): tło i karty w odcieniach czerni z nutą granatu, kolor tylko w akcentach (`#3939BD` i żywy niebieski `#4D8BFF`). Ustawione są **wszystkie** role, bo dla pominiętej biblioteka wstawia własny kolor. Wartości są w `ui/theme/Theme.kt` i `AwareColors.kt` oraz w tabeli w rozdziale 1.1.

| Rola | Wartość |
|---|---|
| `secondary` / `onSecondary` | `#9DBBFF` / `#08204A` |
| `tertiary` / `onTertiary` | `#6C6FE0` / `#04050A` |
| `tertiaryContainer` / `onTertiaryContainer` | `#0B4A8F` / `#D6E4FF` |
| `onError`, `errorContainer` / `onErrorContainer` | `#4A0910`, `#7A1F2B` / `#FFDAD8` |
| `inverseSurface` / `inverseOnSurface` / `inversePrimary` | `#E5E6F2` / `#1B1F36` / `#1B57D0` |
| `surfaceContainerLowest` / `Low` / `Highest` | `#020308` / `#090B13` / `#202538` |
| `surfaceBright` | `#2A3048` |
| `AwareColors.success` | `#3DDC97` |
| `AwareColors.record` / `onRecord` (tylko rekordy) | `#F5C451` / `#3A2A00` |
| `AwareColors.muscleLevel` (mapa mięśni: 0, poniżej 5, 5–9, 10+ serii) | `#2A3046`, `#27488C`, `#3A6BD0`, `#7FB0FF` |
| `AwareColors.bodyMap` (ciało bez partii) | `#1B2030` |
| `AwareColors.planCard`, `planFigure`, `figure` | `#171A3A`, `#2A2E5A`, `#232840` |
| `AwareColors.bar` (słupki objętości) | `#4858B2` |
| Sylwetka partii: kreska, ciało, partia | `#0D0F19`, `#3A4060`, `#4D8BFF` |
| `AwareColors.brandGradient` (tylko ozdoba) | `#00B9F0` 0%, `#087BFA` 55%, `#7138EB` 100%, poziomo |

### Jasny motyw (25.12.2026)

Tło prawie białe, karty i paski białe z obrysem, pola nieco ciemniejsze od karty. Główne przyciski (`#3939BD` z białym tekstem) są takie same jak w ciemnym. Niebieski, złoty, zielony i różowy są ciemniejsze, bo na bieli jasne odcienie byłyby nieczytelne. Od 27.12.2026 karty i linie są ciemniejsze, żeby odcinały się od tła. Najgorszy kontrast tekstu to 4,7:1 (`primary` na karcie planu), a granic kontrolek 3,2:1.

| Rola | Wartość |
|---|---|
| `surface`, `background`, `surfaceContainerLow`, `surfaceBright` | `#F7F8FD` |
| `surfaceContainer`, `surfaceContainerLowest`, `AwareColors.surfaceBar` | `#FFFFFF` |
| `surfaceContainerHigh`, `surfaceVariant` / `surfaceContainerHighest` / `surfaceDim` | `#E6E9F6` / `#DADEEF` / `#D9DCEA` |
| `onSurface` / `onSurfaceVariant` | `#12142A` / `#52566B` |
| `primary` / `onPrimary` | `#1D54D0` / `#FFFFFF` |
| `primaryContainer` / `onPrimaryContainer` | `#3939BD` / `#FFFFFF` |
| `secondary` / `onSecondary` | `#30499C` / `#FFFFFF` |
| `secondaryContainer` / `onSecondaryContainer` | `#DADDF6` / `#1F2358` |
| `tertiary` / `onTertiary`, `tertiaryContainer` / `onTertiaryContainer` | `#4B4FC4` / `#FFFFFF`, `#D6E4FF` / `#0A3568` |
| `outline` / `outlineVariant` | `#74778F` / `#C9CDE0` |
| `error` / `onError`, `errorContainer` / `onErrorContainer` | `#B3202F` / `#FFFFFF`, `#FFDAD8` / `#7A1020` |
| `inverseSurface` / `inverseOnSurface` / `inversePrimary` | `#1C2033` / `#F3F3F8` / `#9DBBFF` |
| `AwareColors.success`, `above` | `#0A6B42`, `#96298F` |
| `AwareColors.record` / `onRecord` (tylko rekordy) | `#7E5200` / `#FFFFFF` |
| `AwareColors.muscleLevel` (mapa mięśni: 0, poniżej 5, 5–9, 10+ serii) | `#C6CBDD`, `#8AADF0`, `#4F7BE0`, `#163F9E` |
| `AwareColors.bodyMap` (ciało bez partii) | `#DCE0EE` |
| `AwareColors.planCard`, `planFigure`, `figure` | `#D6DAF8`, `#B3B9E8`, `#C6CBDF` |
| `AwareColors.bar` (słupki objętości) | `#778BD5` |
| Rysunek ćwiczenia | `#12142A` |
| Sylwetka: kreska, ciało, partia | `#FFFFFF`, `#B6BBCF`, `#1D54D0` |

### Tło i zakładki

**Tło aplikacji (25.12.2026, prośba autora):** na kolorze `surface` leżą dwie szerokie, delikatne poświaty (indygo `#4A4FD0`; u góry po prawej 8% w ciemnym i 7% w jasnym, na dole po lewej 5%; decyzja autora z 26.12.2026) (`ui/theme/Background.kt`), z drobnym ziarnem (w ciemnym motywie białym, w jasnym czarnym), żeby na ekranie nie było widać pierścieni. Karty, paski i arkusze zostają jednolite. Karta planu i nagłówki podsumowań mają jednolite `planCard` (27.12.2026).

**Start: seria i dni (26.12.2026, decyzja autora):** nad kartą planu, prosto na tle, stoją wiersz „tygodnie z rzędu · cel tygodnia” (klikalny, min. 48 dp) i pod nim siedem dni z dzisiejszym na środku. Blok ma pod dniami 12 dp zapasu, jak wnętrze karty, więc do karty planu jest 24 dp.

**Górny pasek w zakładkach (26.12.2026, decyzja autora):** gdy treść jest na samej górze, pasek leży prosto na tle, bez koloru i linii. Po przewinięciu płynnie dostaje `surfaceBar` i linię, a po powrocie na górę je traci. Avatar, tekst i dzwonek stoją zawsze w tym samym miejscu, przy przewijaniu się nie ruszają. Pasek zakładki ma 84 dp zamiast 64, z zawartością bliżej dołu, a pierwsza karta jest 8 dp pod nim (na Starcie wiersz serii stoi tuż pod paskiem, bo ma własny zapas). Avatar ma 44 dp, ikona dzwonka 28 dp, pola dotyku nadal 48 dp. Paski pozostałych ekranów i pasek treningu są zawsze jednolite, a dolne menu leży na tle (27.12.2026).

Wybrana zakładka ma wskaźnik w `primaryContainer`, białą ikonę i napis w `primary`. Przycisk rozpoznaje się po etykiecie, nie po kontraście tła. Liczby o rozróżnianiu kolorów w rozdziale 1.2 dotyczą dawnej palety i nie były przeliczane.

## 8. Rozstrzygnięte wątpliwości

| Nr | Sprawa | Jak jest w aplikacji |
|---|---|---|
| Z-1 | Panel „Konto” (B2) i panel balansu (I13–I18) wysuwają się z boku. MD3 dopuszcza boczny arkusz na telefonie ([side sheets](https://m3.material.io/components/side-sheets/guidelines)), ale `material3` 1.5.0 nie ma takiego komponentu | **Rozstrzygnięte dla balansu (24.12.2026):** boczny arkusz `SideSheet` własnej roboty według opisu MD3. **„Konto” też z boku (decyzja autora z 25.12.2026):** ten sam `SideSheet`; wysuwa się od strony avatara (od 26.12.2026 z lewej) i działa tak samo jak balans |
| Z-2 | „Nowy rekord!” (G1) to snackbar z pucharem, złotem i 3 wierszami, a MD3 odradza ikony i ozdobny tekst w snackbarze | Zwykły snackbar „Nowy rekord: 102,5 kg” z akcją „Szczegóły”; złoto i puchar w wierszu serii |
| Z-3 | F-95: czerwień tylko dla akcji destrukcyjnych, ale J16 pokazuje regresję na czerwono, a plansze i `tokens.json` także błędy pól | Czerwień dla usuwania i błędów; spadek w `onSurfaceVariant` ze strzałką ↓ i tekstem |
| Z-4 | Pasek sesji (D15) ma trzy akcje: notatkę, kolejność i „Zakończ” | Notatka i „Zakończ”; kolejność w menu ćwiczenia |
| P-1–P-6 | Pytania z przeglądu projektu ekranów | Listy to `SegmentedListItem`; dialog danych gościa nie ma „Usuń dane”; gradient tylko jako ozdoba; rejestracja prosi o nazwę i hasło, resztę uzupełnia się w profilu; błąd logowania to „Nieprawidłowa nazwa użytkownika lub hasło”; „Pozostań zalogowany” działa |

## Czego nie sprawdzono

- Obejrzałem ok. 60 ze 143 plansz, co najmniej dwie z każdej grupy. Wszystkie 143 przeszły przez skrypt (kontrast, rozmiary celów, czcionki, zaokrąglenia, przepełnienia).
- Zasady są wprowadzone w aplikacji i sprawdzane na emulatorze (stan z 27.12.2026). Czytnika ekranu TalkBack nie sprawdzano.
