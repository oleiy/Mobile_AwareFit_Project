# Notatki z wytycznych (sprawdzone 23.12.2026)

Ustalenia ze stron otwartych w przeglądarce. Uzupełniane przy kolejnych grupach.

**Wariant oceny (decyzja autora):** aktualny M3. Expressive tam, gdzie wariant bazowy jest niezalecany, a zamiennik jest stabilny w `material3` 1.5.0 (BOM 2026.12.00). Ozdoby Expressive to najwyżej zalecenia.

## Stan API w `material3` 1.5.0

Sprawdzone w adnotacjach pobranej biblioteki (`javap`) i w [informacjach o wydaniu](https://developer.android.com/jetpack/androidx/releases/compose-material3).

- Stabilne: `ShortNavigationBar`, `ButtonGroup`, `ToggleButton`, `SegmentedListItem`, `MediumFlexibleTopAppBar`, `TopAppBar`, `DropdownMenuPopup`, `DropdownMenuGroup`, `ModalWideNavigationRail`, `DatePickerDialog`, `DateRangePicker`, `TimePicker`, `SwipeToDismissBox`, `PrimaryTabRow`, `SecondaryTabRow`, `HorizontalFloatingToolbar`, `LinearWavyProgressIndicator`, `SearchBar` (jedna wersja).
- Wymagają `@OptIn`: `ModalBottomSheet`, `TooltipBox`, `PlainTooltip`, `LoadingIndicator`.

## Ustalenia

| Temat | Ustalenie | Źródło |
|---|---|---|
| Przyciski | Jeden wypełniony na stronę („ideally”); etykieta 1–3 słowa, bez zawijania; wysokość domyślna 40 dp, cel dotyku 48 dp; padding małego 16 dp, 24 dp niezalecany | [guidelines](https://m3.material.io/components/buttons/guidelines), [specs](https://m3.material.io/components/buttons/specs) |
| Kontrast przycisków | 3:1 z tłem: dla wypełnionych i tonalnych mierzony od kontenera, dla obrysowanych i tekstowych od etykiety | [accessibility](https://m3.material.io/components/buttons/accessibility) |
| Pola tekstowe | Domyślnie wypełnione; obrysowane, gdy wypełnione mają słaby kontrast; jeden wariant w formularzu; odstęp min. 20 dp | [guidelines](https://m3.material.io/components/text-fields/guidelines) |
| Pola: błędy | Tekst błędu zastępuje pomocniczy i mówi, jak poprawić; ikona błędu; pola wymagane muszą być oznaczone | [guidelines](https://m3.material.io/components/text-fields/guidelines) |
| Pola: wymiary | Bazowe: narożnik 4 dp; Expressive: 16 dp. Bazowe nadal wspierane | [specs](https://m3.material.io/components/text-fields/specs) |
| App bar | Mały: title large; medium flexible: headline medium i podtytuł label large; po przewinięciu tło `surfaceContainer`; najwyżej 2 akcje; unikać menu ⋮ w pasku | [guidelines](https://m3.material.io/components/app-bars/guidelines), [specs](https://m3.material.io/components/app-bars/specs) |
| Dialog | Najwyżej 2 akcje: potwierdzająca (przy krawędzi) i odrzucająca; 28 dp, szer. 280–560 dp, padding 24 dp, `surfaceContainerHigh` | [guidelines](https://m3.material.io/components/dialogs/guidelines), [specs](https://m3.material.io/components/dialogs/specs) |
| Postęp | Jeden wskaźnik dla całej grupy; do 200 ms bez wskaźnika, 200 ms–5 s loading indicator, dłużej progress; stop indicator, gdy tor ma mniej niż 3:1 | [guidelines](https://m3.material.io/components/progress-indicators/guidelines) |
| Listy | **Źródła Google się różnią:** Overview mówi, że bazowa lista jest nadal dostępna, a tabela w Specs podaje „Not recommended. Use expressive lists instead.” Dzielniki ograniczać do list bez kontenera, w kontenerze odstępy | [overview](https://m3.material.io/components/lists/overview), [specs](https://m3.material.io/components/lists/specs), [guidelines](https://m3.material.io/components/lists/guidelines) |
| Checkbox | 18 dp, narożnik 2 dp, cel 48 dp, etykieta `onSurface` | [specs](https://m3.material.io/components/checkbox/specs) |
| Role kolorów | Tylko pary „X” i „on X”; `outline` dla ważnych granic, `outlineVariant` dla ozdób; snackbar używa ról inverse | [roles](https://m3.material.io/styles/color/roles) |
| Kontrast | Tekst 4,5:1; duży tekst i grafika 3:1; stany wyłączone bez wymogu | [color contrast](https://m3.material.io/foundations/designing/color-contrast) |
| Cele dotyku | Min. 48 × 48 dp, zwykle 8 dp odstępu | [structure](https://m3.material.io/foundations/designing/structure) |
| Skalowanie | Min. 200%; powiększanie kontenera, układanie w pionie, przewijanie | [text resizing](https://m3.material.io/foundations/writing/text-resizing) |
| Kształt | 0, 4, 8, 12, 16, 20, 28, 32, 48 dp i pełne | [corner radius](https://m3.material.io/styles/shape/corner-radius-scale) |
| Elewacja | Domyślnie różnica tonu; zasłona `scrim` 32% | [elevation](https://m3.material.io/styles/elevation/applying-elevation) |
| Teksty | Pisać do użytkownika („Ty”), nie mieszać „mój” i „Twój”, unikać pierwszej osoby aplikacji; opisywać skutek i sposób cofnięcia | [word choice](https://m3.material.io/foundations/content-design/style-guide/word-choice), [best practices](https://m3.material.io/foundations/content-design/style-guide/ux-writing-best-practices) |
| Gridy | Dawny adres `/layout/understanding-layout/spacing` przekierowuje do `/layout/grids-spacing/spacing` | [spacing](https://m3.material.io/foundations/layout/grids-spacing/spacing) |

## Uzupełnienie do `zasady_ui.md` (23.12.2026)

Audyt ekran po ekranie zakończono na grupie A. Zastępuje go `../zasady_ui.md`.

| Temat | Ustalenie | Źródło |
|---|---|---|
| Dolna nawigacja | 3–5 celów; bazowy pasek „no longer recommended”; aktywna ikona wypełniona; etykiety bez zawijania | [guidelines](https://m3.material.io/components/navigation-bar/guidelines), [specs](https://m3.material.io/components/navigation-bar/specs) |
| Karty | 12 dp, padding 16 dp, między kartami najwyżej 8 dp; obrysowana: `surface` + `outlineVariant` | [specs](https://m3.material.io/components/cards/specs) |
| Arkusz dolny | Tło `surfaceContainerLow`; początkowo do 50% wysokości; dla przeciągania potrzebna alternatywa | [specs](https://m3.material.io/components/bottom-sheets/specs), [guidelines](https://m3.material.io/components/bottom-sheets/guidelines), [accessibility](https://m3.material.io/components/bottom-sheets/accessibility) |
| Arkusz boczny | Na telefonie wersja modalna; w `material3` 1.5.0 brak komponentu | [guidelines](https://m3.material.io/components/side-sheets/guidelines) |
| Menu | Niedostępną akcję wyłączać, nie usuwać; najwyżej 1–2 przerwy między grupami | [guidelines](https://m3.material.io/components/menus/guidelines) |
| Snackbar | Jeden naraz, do 2 wierszy, jedna akcja, unikać ikon; role inverse | [guidelines](https://m3.material.io/components/snackbar/guidelines), [specs](https://m3.material.io/components/snackbar/specs) |
| Chipy | Assist i suggestion odradzane, zamiast nich przycisk XS; filter i input zostają | [specs](https://m3.material.io/components/chips/specs) |
| Grupy przycisków | Connected zastępuje segmented; na całą szerokość; jeden wiersz | [guidelines](https://m3.material.io/components/button-groups/guidelines) |
| Zakładki | Primary pod paskiem, secondary w treści | [guidelines](https://m3.material.io/components/tabs/guidelines) |
| Data i czas | Okno modalne na telefonie; tarcza nie do wartości stopera | [date](https://m3.material.io/components/date-pickers/guidelines), [time](https://m3.material.io/components/time-pickers/guidelines) |
| Warstwy stanów | Hover 8%, focus i press 10%, drag 16% | [state layers](https://m3.material.io/foundations/interaction/states/state-layers) |
| Typografia | Wartości skali przepisane do `zasady_ui.md` | [tokens](https://m3.material.io/styles/typography/type-scale-tokens) |

Niesprawdzone: FAB (nie występuje na obejrzanych planszach), Material Theme Builder (schemat przeliczony własnym skryptem).
