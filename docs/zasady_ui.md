# AwareFit – zasady wdrażania widoków

Stan na 23.12.2026. Z tego pliku korzystamy przy budowaniu każdego ekranu w Compose. Co ekran robi, mówi `../AwareFit_funkcjonalnosci.md`; jak wygląda, mówi plansza w `ekrany/`; **jak go zbudować, mówi ten plik**.

**Gdy plansza i zasada się różnią, wygrywa zasada**, bo ścisły Material 3 jest ważniejszy niż zgodność z planszą (decyzja z 19.12.2026). Gdy różni się *działanie* ekranu, pytamy autora.

**Wariant Material 3:** aktualny. Nowy (Expressive) komponent stosujemy tam, gdzie Google odradza poprzedni, a zamiennik jest stabilny w `material3` 1.5.0. Ozdób Expressive nie dodajemy.

Oznaczenia: bez dopisku = wymóg MD3, WCAG albo decyzja projektu; **[zalecenie]** = nasz wybór, wytyczne tego nie narzucają.

Aplikację piszemy od nowa (decyzja z 23.12.2026), więc zasady nie zakładają żadnego gotowego kodu i obowiązują od pierwszego ekranu.

## 1. Motyw

### 1.1 Kolory

W kodzie ekranu nie ma wartości hex. Kolor pochodzi z `MaterialTheme.colorScheme` albo, gdy MD3 nie ma takiej roli, z `AwareColors`. Pełna lista ról do wpisania w motyw jest w rozdziale 7. Łączymy tylko pary „X” i „onX” ([role](https://m3.material.io/styles/color/roles)).

| Do czego | Rola | Wartość | Kontrast |
|---|---|---|---|
| Tło ekranu | `surface` | `#090D1B` | |
| Karty, menu | `surfaceContainer` | `#111830` | 1,10 do tła, dlatego karta ma obrys |
| Dialogi, karty w arkuszu | `surfaceContainerHigh` | `#182247` | 1,25 do tła |
| Paski: górny i dolny | `AwareColors.surfaceBar` | `#141C3A` | |
| Główny przycisk, link, zaznaczenie, bieżący słupek | `primary` / `onPrimary` | `#6C9BF5` / `#06122B` | 6,77 |
| Przycisk tonalny, wybrany chip, wskaźnik zakładki | `secondaryContainer` / `onSecondaryContainer` | `#1E2F66` / `#D6E4FF` | 9,92 |
| Pozostałe słupki wykresu | `tertiary` | `#087BFA` | 4,36 na karcie |
| Tekst główny | `onSurface` | `#F4F5F7` | 16,08 na karcie |
| Tekst pomocniczy, **podpowiedzi w polach**, osie | `onSurfaceVariant` | `#A9B3D0` | 8,39 na karcie |
| Granice kontrolek: pola, chipy, puste kółko serii | `outline` | `#7F89B0` | 5,10 na karcie |
| Dzielniki, obrys kart, siatka wykresu | `outlineVariant` | `#222C4A` | ozdobne, bez wymogu |
| Błąd i usuwanie | `error` | `#FF6B6B` | 6,32 na karcie |
| Sukces, „w zakresie” | `AwareColors.success` | `#3DDC97` | 9,93 na karcie |
| **Tylko rekord** | `AwareColors.record` | `#F5C451` | 10,77 na karcie |
| „Powyżej zakresu” | `AwareColors.above` | `#B69CFF` | 7,68 na karcie |

Wymagane minimum: tekst 4,5:1, duży tekst, ikony i granice kontrolek 3:1; stany wyłączone są zwolnione ([kontrast](https://m3.material.io/foundations/designing/color-contrast), [stany](https://m3.material.io/foundations/interaction/states/applying-states)).

Kolory z plansz, których **nie przenosimy**:

| Na planszy | Problem | Zamiast tego |
|---|---|---|
| `#5F6A9A`: podpowiedzi w seriach i polach (D14–F7) | 2,64–3,70:1, za mało dla tekstu | `onSurfaceVariant` |
| `#3A4575`: puste kółko zatwierdzania serii | 1,91:1 na karcie, za mało dla kontrolki | `outline` |
| `#7138EB` w słupkach i pod tekstem | 3,07:1 z ciemną liczbą | jednolite `tertiary` i `primary` |
| Gradient na przyciskach, paskach postępu, pierścieniach i dniach passy | decyzja: gradient tylko jako ozdoba | jednolite `primary` |
| `#1B2A5C`, `#2B3A70`, `#17204A` i inne odcienie granatu | niepotrzebne warianty | najbliższa rola z tabeli wyżej |

Gradient zostaje w dwóch miejscach: logo (także „Fit” w nazwie i poświata na ekranie powitalnym) i avatar. Linii pod górnym paskiem **nie ma** (decyzja z 23.12.2026), choć plansze ją pokazują.

**Jeden ciemny motyw.** Aplikacja jest ciemna także przy jasnym systemie, bez kolorów dynamicznych. Wynika z tego:

- jasne ikony pasków systemowych, ciemny ekran startowy;
- okna aplikacji są nasze, z Compose, więc są ciemne; wygląd powiadomień ustala system i tego nie zmieniamy;
- rysunki ćwiczeń są białe, więc nigdy nie kładziemy ich na jasnym tle.

MD3 nie wymaga dwóch motywów ([system kolorów](https://m3.material.io/styles/color/system/overview)), ale wytyczne jakości Androida zalecają obsługę obu (`Theme_Support`, [core app quality](https://developer.android.com/docs/quality-guidelines/core-app-quality)). To świadome odstępstwo. Zdanie do dokumentacji:

> Aplikacja używa jednego, ciemnego motywu, bo jest częścią identyfikacji AwareFit. Kolory są przypisane do ról Material 3, więc jasny motyw można dodać bez zmian w ekranach.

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

- Kształty tylko z `MaterialTheme.shapes`: 4, 8, 12, 16, 20, 28, 32, 48 dp albo pełne ([skala](https://m3.material.io/styles/shape/corner-radius-scale)). Karta 12, pole serii 8, dialog i góra arkusza 28, przycisk pełny. Wartości 10, 14, 18 i 24 px z plansz zaokrąglamy do skali.
- Margines ekranu 16 dp. Padding karty 16 dp ([karty](https://m3.material.io/components/cards/specs)). Między kartami i przyciskami w pionie 12 dp. W grupie chipów lub przycisków 8 dp.
- Między polami formularza min. 20 dp ([pola](https://m3.material.io/components/text-fields/guidelines)).
- Głębię dają odcienie powierzchni, nie cienie ([elewacja](https://m3.material.io/styles/elevation/applying-elevation)).

Świadome odstępstwo: MD3 podaje między kartami najwyżej 8 dp, projekt ma 12 dp (decyzja autora).

## 2. Komponenty

„OptIn” oznacza, że element wymaga `@OptIn(ExperimentalMaterial3Api::class)`. Reszta jest w 1.5.0 stabilna.

### 2.1 Szkielet i nawigacja

| Element | Czym zbudować | Zasady |
|---|---|---|
| Ekran | `Scaffold` | `innerPadding` zawsze użyty; treść przewijana |
| Górny pasek | `AwareTopBar` (`TopAppBar`) | Na 4 ekranach głównych logo po lewej od tytułu (`showLogo = true`). Bez linii pod paskiem. Tytuł jednowierszowy, najwyżej 2 akcje ([app bar](https://m3.material.io/components/app-bars/guidelines)). Strzałka = cofnij, ✕ = porzuć edycję |
| Dolny pasek | `ShortNavigationBar` + `ShortNavigationBarItem` | Zastępuje `NavigationBar`, który jest „no longer recommended” ([specs](https://m3.material.io/components/navigation-bar/specs)). Aktywna ikona wypełniona, pozostałe konturowe; etykieta zawsze, bez zawijania. **Napis wybranej zakładki** to `onSurface` w wadze 500, pozostałych `onSurfaceVariant` w wadze 400 (decyzja z 23.12.2026, zamiast domyślnego koloru akcentu). Jedyne miejsce, gdzie ustawiamy `fontWeight` ręcznie. Pasek tylko na 4 ekranach głównych |
| Baner sesji | karta nad dolnym paskiem, w `bottomBar` | Dzięki temu nie zasłania końca listy |
| Zakładki w ekranie | `PrimaryTabRow`; niżej w treści `SecondaryTabRow` | Dla powiązanych treści, etykieta krótka ([tabs](https://m3.material.io/components/tabs/guidelines)) |
| Plakietka powiadomień | `BadgedBox` + `Badge` | Domyślne kolory; licznik także w opisie ikony ([badges](https://m3.material.io/components/badges/guidelines)) |

### 2.2 Akcje

| Element | Czym zbudować | Zasady |
|---|---|---|
| Główna akcja | `Button` | Najlepiej **jedna** wypełniona na ekran; etykieta 1–3 słowa, bez zawijania ([przyciski](https://m3.material.io/components/buttons/guidelines)) |
| Druga w kolejności | `FilledTonalButton` | „Dodaj serię”, „Pusty trening” obok „Rozpocznij” |
| Mało ważna, w dialogu | `TextButton` | |
| Mały przycisk w karcie („Przerwa 02:00”, „Notatka”, „Funkcje 2/3”) | `OutlinedButton` albo `FilledTonalButton` w rozmiarze XS (`ButtonDefaults.ExtraSmallContainerHeight`, 32 dp) | To akcje, nie chipy: `AssistChip` jest odradzany na rzecz przycisku XS ([chipy](https://m3.material.io/components/chips/specs)) |
| Ikona | `IconButton` | Domyślny rozmiar, bez `Modifier.size(40.dp)`; cel 48 dp ([ikony](https://m3.material.io/components/icon-buttons/accessibility)) |
| Przełącznik 2–4 widoków (1RM / Ciężar / Objętość, 7 / 30 dni) | `ButtonGroup` z `ToggleButton` i kształtami `connected…ButtonShapes` | Zastępuje segmented button ([grupy](https://m3.material.io/components/button-groups/guidelines)); na całą szerokość |
| Filtr, okres („4 tyg.”, „8 tyg.”) | `FilterChip` z ikoną ✓ po zaznaczeniu | Do 20 znaków, odstęp 8 dp ([chipy](https://m3.material.io/components/chips/guidelines)) |
| Etykieta bez akcji („Dziś”, „Czwartek”, „Pusty trening”) | tekst na `Surface` z `secondaryContainer` | Bez obrysu, żeby nie wyglądała na chip |

Jedna wypełniona akcja w trwającym treningu **[zalecenie]**: „Zakończ” wypełniony, „Dodaj ćwiczenie” tonalny. W pustym treningu bez ćwiczeń odwrotnie. Dopóki jest co robić, główny przycisk prowadzi dalej.

### 2.3 Treść

| Element | Czym zbudować | Zasady |
|---|---|---|
| Karta | wspólny `AwareCard`: `OutlinedCard` z `surfaceContainer` i obrysem `outlineVariant` | Jeden temat na kartę; nie wkładaj w karty treści, której wystarczy nagłówek i odstęp ([karty](https://m3.material.io/components/cards/guidelines)). Domyślny `Card` ma inne tło, nie używamy |
| Lista | `SegmentedListItem` z `ListItemDefaults.segmentedShapes` i odstępem `SegmentedGap` | Bez dzielników. Strony Google podają sprzecznie, czy zwykły `ListItem` jest odradzany ([overview](https://m3.material.io/components/lists/overview), [specs](https://m3.material.io/components/lists/specs)); bierzemy nowszy. Ikona w wierszu ma sens tylko wtedy, gdy robi coś innego niż dotknięcie wiersza |
| Zaznaczony wiersz | kolor **i** ikona ✓, radio albo checkbox | |
| Tabela serii | własny komponent, rozdział 3 | |
| Kalendarz passy | własny komponent | Dzień to jeden przycisk 48 dp z pełnym opisem („12 listopada, trening, rekord”) |
| Wykres | `Canvas` | Rozdział 2.6 |
| Obraz ćwiczenia | `AsyncImage` | Opis „Rysunek: nazwa”; miniatura obok nazwy ma opis `null` |

### 2.4 Wprowadzanie danych

| Element | Czym zbudować | Zasady |
|---|---|---|
| Pole | `OutlinedTextField` z `label` | Jeden wariant w całej aplikacji; jednostka w `suffix`; etykieta nie znika, `placeholder` jej nie zastępuje |
| Lista rozwijana | `ExposedDropdownMenuBox` | System treningowy, dzień tygodnia |
| Wyszukiwanie | `SearchBarDefaults.InputField` w pasku pod tytułem (jedna z trzech wersji jest stabilna, pozostałe OptIn) | Kontener pełny, ikona lupy, „Wyczyść” po wpisaniu ([search](https://m3.material.io/components/search/guidelines)) |
| Filtr listy (partia, funkcja) | Dwa przyciski obok siebie (`weight(1f)`): `OutlinedButton`, po wyborze `FilledTonalButton`, ikona rozwijania; otwierają `ModalBottomSheet` | Zamiast pól rozwijanych i chipów (decyzja z 23.12.2026). Zawsze oba, tej samej szerokości; niedostępny wyłączony. Długa nazwa kończy się wielokropkiem, kilka wartości to „Partie: 3”. Pełne zaokrąglenie jak w wyszukiwarce. Wyszukiwarka i przyciski są przypięte nad listą |
| Data | `DatePickerDialog` | |
| Zakres dat | `DateRangePicker` na pełnym ekranie | Kropek z treningami (H7) nie robimy: standardowe okno ich nie ma, a decyzja mówi o standardowym |
| Godzina rozpoczęcia | `TimePickerDialog`, tryb 24 h | |
| Czas trwania, własna przerwa | pola liczbowe godz. / min / s | To nie godzina: MD3 odradza tarczę do wartości stopera ([time pickers](https://m3.material.io/components/time-pickers/guidelines)) |
| Checkbox, radio, przełącznik | wiersz z `toggleable` / `selectable`, kontrolka z `onClick = null` | Klikalny cały wiersz ([api defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults)) |

### 2.5 Warstwy

| Element | Kiedy | Zasady |
|---|---|---|
| Dialog `AlertDialog` | Decyzja, której nie wolno przeoczyć | Najwyżej 2 akcje, potwierdzająca przy krawędzi ([dialogi](https://m3.material.io/components/dialogs/guidelines)) |
| Arkusz `ModalBottomSheet` (OptIn) | Lista akcji z opisami, szczegóły, wybór | Domyślne tło i uchwyt; karty w środku `surfaceContainerHigh`. Otwiera się najwyżej do połowy ekranu, dalej przeciągnięciem ([arkusze](https://m3.material.io/components/bottom-sheets/guidelines)). Na pełnej wysokości przycisk ✕ |
| Menu `DropdownMenuPopup` + `DropdownMenuGroup` | Do ok. 5 krótkich akcji pod ⋮ | Akcja niszcząca na końcu, w osobnej grupie. Akcję chwilowo niedostępną wyłączamy, nie ukrywamy ([menu](https://m3.material.io/components/menus/guidelines)) |
| Snackbar | Potwierdzenie, które można przeoczyć | Do 2 wierszy, jedna akcja, bez ikon i ozdobnego tekstu, kolory domyślne ([snackbar](https://m3.material.io/components/snackbar/guidelines)) |

Świadome odstępstwo: arkusz z przyciskiem zatwierdzającym na dole (np. wybór partii) otwieramy od razu w pełnej wysokości (`skipPartiallyExpanded = true`), żeby przycisk był widoczny.

Jeśli zawartość arkusza nie mieści się na pełnej wysokości albo prowadzi dalej, robimy zwykły ekran.

### 2.6 Wykresy

MD3 nie opisuje wykresów, więc to **[zalecenie]** oparte na kontraście i zasadzie „kolor nigdy sam”.

- Jeden kolor serii: słupki `tertiary`, wybrany lub bieżący `primary` **z podpisaną wartością**; linia `primary`.
- Siatka `outlineVariant`, podpisy osi `bodySmall` w `onSurfaceVariant`. Najwyżej 4 linie poziome.
- Oś objętości zaczyna się od zera. Oś 1RM i ciężaru może nie, ale skala jest podpisana.
- Podpisy nie wychodzą poza kartę: ostatni jest wyrównany do prawej. Na planszy B1 „12,4” i „16.11” są ucięte.
- Dotknięcie słupka pokazuje wartość; cel sięga całej wysokości wykresu.
- Dla TalkBacka cały wykres ma jeden opis z sensem, np. „Objętość tygodniowa, 8 tygodni. Ostatni tydzień 12,4 tony, najwyższy 12,6 tony”.
- Mniej niż 2 punkty: tekst zamiast wykresu (J10).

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

- W sesji przed wartościami są „Seria” i „Poprzednio”, za nimi RIR i ✓. Przy ćwiczeniach cardio nie ma kolumny RIR (decyzja autora, 24.12.2026).
- Wiersz ma min. 48 dp wysokości, a każde pole 48 dp celu dotyku. Szerokości kolumn przez `weight`, nie w dp.
- Pole: tło `surfaceContainerHigh`, obrys 1 dp `outline`, aktywne 2 dp `primary`. Bez obrysu pole ma tylko 1,1–1,2:1 do karty i nie widać, że da się je edytować.
- **Podpowiedź a wpisana wartość:** podpowiedź `bodyLarge` w `onSurfaceVariant`, wpisana `titleMedium` w `onSurface`. Różnią się wagą i kolorem. Puste pole ma podpowiedź także bez historii ćwiczenia: „0”, przy czasie „0:00”, przy RIR „–” (0 w RIR to prawdziwa wartość).
- Klawiatura `KeyboardType.Decimal` dla ciężaru i dystansu, `Number` dla powtórzeń i RIR; „Dalej” przechodzi do następnego pola. Przyjmujemy przecinek i kropkę, pokazujemy przecinek. Wejście w pole zaznacza całą wartość.
- ✓ to `OutlinedIconToggleButton` z rolą checkboxa i ikoną fajki w obu stanach: niezatwierdzony z obrysem `outline` i ikoną `onSurfaceVariant`, zatwierdzony wypełniony `primary`. Można go cofnąć.
- Seria z rekordem: puchar zamiast numeru, wartość w `record`, w opisie słowo „rekord”.
- Usuwanie serii ma widoczny przycisk; przesunięcie palcem może być tylko dodatkiem ([listy](https://m3.material.io/components/lists/accessibility)).
- **TalkBack:** pole czyta „Seria 2, ciężar w kilogramach, 32,5”, przycisk „Zatwierdź serię 2”. Nagłówki kolumn nie wystarczą.
- **Duży tekst:** od skali ok. 1,5 „Poprzednio” schodzi do drugiego wiersza pod serią. Tabeli nie przewijamy w poziomie.

## 4. Wzorce zachowania

**Usuwanie i odrzucanie**
- Zawsze dialog. Tytuł to pytanie z nazwą rzeczy („Usunąć trening?”), treść mówi, co zniknie, a co zostanie, przyciski to „Anuluj” i konkretny czasownik („Usuń”), nigdy „Tak” / „OK”.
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
- Domyślne animacje komponentów i `MotionScheme.standard()`, przeznaczony dla aplikacji użytkowych ([motion](https://m3.material.io/styles/motion/overview/how-it-works)). Własnych animacji nie dodajemy.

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
1. Przeczytane numery F-xx i reguły z `CLAUDE.md` dla tego ekranu.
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

Szybkie sprawdzenie punktu 5 (w katalogu głównym projektu; ścieżkę dopasuj, jeśli nowa aplikacja powstanie w innym katalogu niż `android`):

```powershell
Get-ChildItem android\app\src\main\java -Recurse -Filter *.kt | Where-Object FullName -notmatch 'ui\\theme' | Select-String 'Color\(0x|fontSize|RoundedCornerShape\(|Text\("'
```

Wynik trzeba przejrzeć: np. `Text("${index + 1}. $step")` jest w porządku, bo nie zawiera tekstu interfejsu.

## 7. Pełna paleta motywu

Przyjęta 23.12.2026. Ustawiamy **wszystkie** role od razu, przed pierwszym ekranem. Dla roli pominiętej biblioteka wstawia własny kolor, niedobrany do granatowej palety.

### 7.1 Kolory podstawowe

| Rola | Wartość |
|---|---|
| `primary` / `onPrimary` | `#6C9BF5` / `#06122B` |
| `primaryContainer` / `onPrimaryContainer` | `#1E2F66` / `#D6E4FF` |
| `secondary` / `onSecondary` | `#6C9BF5` / `#06122B` |
| `secondaryContainer` / `onSecondaryContainer` | `#1E2F66` / `#D6E4FF` |
| `tertiary` / `onTertiary` | `#087BFA` / `#06122B` |
| `background`, `surface`, `surfaceContainerLowest` | `#090D1B` |
| `onBackground`, `onSurface` | `#F4F5F7` |
| `surfaceContainerLow`, `surfaceContainer` | `#111830` |
| `surfaceContainerHigh`, `surfaceVariant` | `#182247` |
| `onSurfaceVariant` | `#A9B3D0` |
| `outline` / `outlineVariant` | `#7F89B0` / `#222C4A` |
| `error` | `#FF6B6B` |
| `scrim` | `#000000` |
| `AwareColors.surfaceBar` | `#141C3A` |
| `AwareColors.success` | `#3DDC97` |
| `AwareColors.brandGradient` (tylko ozdoba) | `#00B9F0` 0%, `#087BFA` 55%, `#7138EB` 100%, poziomo |

### 7.2 Kolory uzupełniające

| Rola | Wartość | Kontrast |
|---|---|---|
| `onError` | `#4A0910` | 5,66 na `error` |
| `errorContainer` / `onErrorContainer` | `#7A1F2B` / `#FFDAD8` | 7,91 |
| `tertiaryContainer` / `onTertiaryContainer` | `#0B3F86` / `#D6E4FF` | 7,92 |
| `inverseSurface` / `inverseOnSurface` | `#E3E7F2` / `#1A2138` | 12,88 |
| `inversePrimary` (akcja w snackbarze) | `#00658A` | 5,26 na `inverseSurface` |
| `surfaceDim` / `surfaceBright` | `#090D1B` / `#2A3563` | |
| `surfaceContainerHighest` | `#202B55` | 12,52 dla `onSurface` |
| `AwareColors.record` / `onRecord` | `#F5C451` / `#3A2A00` (z plansz) | 8,54 |
| `AwareColors.above` | `#B69CFF` (z plansz) | 7,68 na karcie |

### 7.3 Uzasadnienie

Od 23.12.2026 `primary` to `#6C9BF5` (decyzja autora: poprzedni cyan był za jaskrawy). Poniższe porównanie i liczby o rozróżnianiu cyanu dotyczą koloru z logo, `#00B9F0`, i nie były przeliczane.

**Porównanie ze schematem Google.** Dla koloru startowego `#00B9F0` algorytm Tonal Spot dałby `primary` `#8DCFF1`, tło `#0F1417` i `secondaryContainer` `#364954`: bledszy cyan i prawie szare powierzchnie. (Przeliczyłem to własnym skryptem według modelu HCT, sprawdzonym na schemacie bazowym `#6750A4`; samego Material Theme Buildera nie uruchamiałem.) Nasza paleta jest bardziej nasycona, ale role i kontrast tekstu spełniają wymagania, więc nie ma powodu jej wymieniać.

**Słabsze miejsce:** przycisk tonalny `#1E2F66` ma 1,38:1 do karty, a MD3 podaje 3:1 dla kontenera przycisku ([przyciski](https://m3.material.io/components/buttons/accessibility)). Domyślny ciemny schemat Google też tego nie spełnia (2,00:1). Jaśniejszy `#2A4086` dałby 1,82:1, nadal za mało, więc zostaje `#1E2F66`: przycisk rozpoznaje się po etykiecie (9,92:1).

**Proporcje 60-30-10** to ogólna wskazówka projektowa, nie MD3. Na obejrzanych planszach tło i karty dominują, a cyan jest akcentem. Po usunięciu gradientów akcentu będzie jeszcze mniej, co pomaga głównemu przyciskowi.

## 8. Do decyzji autora

Do czasu odpowiedzi stosujemy rekomendację; jest już wpisana przy etapach w `etapy.md`.

| Nr | Sprawa | Rekomendacja | Potrzebne |
|---|---|---|---|
| Z-1 | Panel „Konto” (B2) i panel balansu (I13–I18) wysuwają się z boku. MD3 dopuszcza boczny arkusz na telefonie ([side sheets](https://m3.material.io/components/side-sheets/guidelines)), ale `material3` 1.5.0 nie ma takiego komponentu | „Konto” jako `ModalBottomSheet`, balans jako zwykły ekran z zakładkami | poziom 2 |
| Z-2 | „Nowy rekord!” (G1) to snackbar z pucharem, złotem i 3 wierszami, a MD3 odradza ikony i ozdobny tekst w snackbarze | Zwykły snackbar „Nowy rekord: 102,5 kg” z akcją „Szczegóły”; złoto i puchar w wierszu serii | poziom 2 |
| Z-3 | F-95: czerwień tylko dla akcji destrukcyjnych, ale J16 pokazuje regresję na czerwono, a plansze i `tokens.json` także błędy pól | Czerwień dla usuwania i błędów; regresja w `onSurfaceVariant` ze strzałką ↓ i tekstem | poziom 2 |
| Z-4 | Pasek sesji (D15) ma trzy akcje: notatkę, kolejność i „Zakończ” | Notatka i „Zakończ”; kolejność w menu ćwiczenia | poziom 2 |
| P-1–P-6 | Pytania z `audyt_md3/raport.md` (listy, „Usuń dane”, gradient, rejestracja, błąd logowania, „Pozostań zalogowany”) | Jak w raporcie; P-1 i P-3 są już wpisane w zasady | poziom 2 |

## Czego nie sprawdzono

- Obejrzałem ok. 60 ze 143 plansz, co najmniej dwie z każdej grupy. Wszystkie 143 przeszły przez skrypt (kontrast, rozmiary celów, czcionki, zaokrąglenia, przepełnienia).
- Zasad nie wypróbowano jeszcze na emulatorze. Nazwy komponentów sprawdzono w bibliotece `material3` 1.5.0; próbą będzie pierwszy ekran nowej aplikacji.
- Dokładniejsze ustalenia ze źródeł: `audyt_md3/notatki_md3.md`.
