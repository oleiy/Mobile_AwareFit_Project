# Audyt MD3 ekranów AwareFit

> **PRÓBKA FORMATU: tylko grupa A (9 z 143 plansz).** Sekcje 1, 2 i 4 są częściowe, 5 i 6 powstaną po wszystkich grupach.

Data: 23.12.2026. Kryterium: **aktualny M3** (decyzja autora) – Expressive tam, gdzie wariant bazowy jest niezalecany, a zamiennik jest stabilny w `material3` 1.5.0. Ustalenia ze stron: [notatki_md3.md](notatki_md3.md).

**Zgodność materiału:** wszystkie 143 plansze, `canvas.json` i `tokens.json` mają te same sumy SHA-256 co canvas online.

**Wagi:** krytyczna (łamie MD3 lub dostępność i prowadzący to zauważy), istotna, drobna, zalecenie.

## 1. Podsumowanie (grupa A)

| Krytyczne | Istotne | Drobne | Zalecenia |
|---|---|---|---|
| 1 | 5 | 6 | 4 |

Do tego 6 uwag globalnych (sekcja 2), nieliczonych w tabeli.

Najważniejsze poprawki w grupie A:

1. A9: usunięcie danych gościa przenieść do osobnego potwierdzenia (A-01).
2. A4, A5: podać pełne wymagania hasła i nie pokazywać `haslo1234` jako poprawnego (A-02).
3. A2–A5: przewijanie i obsługa klawiatury ekranowej (A-05).
4. A7: jeden wskaźnik postępu zamiast dwóch (A-04).

**Co już jest zgodne:** hierarchia przycisków na A1 (wypełniony, tonalny, tekstowy) i jeden wypełniony na ekran; pola 56 dp z etykietą, tekstem pomocniczym i odstępem 32 dp; jeden wariant pól w formularzu; ikony 48 × 48 dp z etykietami dla czytnika; wymiary dialogu (28 dp, padding 24 dp, zasłona 32%); kontrast zwykłego tekstu od 6,77:1 wzwyż; statusy na A7 jako ikona i tekst; brak przepełnień po zmianie na Roboto.

## 2. Uwagi globalne (na razie te, które dotyczą grupy A)

| ID | Co jest | Co mówi MD3 | Co zrobić w Compose | Plansze | Waga |
|---|---|---|---|---|---|
| G-01 | Przyciski wypełnione mają gradient. Tekst `#06122B` ma na nim od 8,15:1 (cyan) do 4,63:1 (blue) | Kontener: Primary, etykieta: On primary ([specs](https://m3.material.io/components/buttons/specs)) | `Button` bez własnych kolorów; kontrast wszędzie 8,15:1. Decyzja już zapadła | 83 plansze; w grupie A wszystkie poza A7 | istotna |
| G-02 | Czcionka Poppins | Roboto jest domyślna, ale MD3 dopuszcza inną ([typography](https://m3.material.io/styles/typography/type-scale-tokens)). To zgodność z decyzją, nie wymóg MD3 | Domyślna `Typography()`. W grupie A Roboto jest węższe, a tytuł A9 mieści się w jednej linii zamiast w dwóch | 143 | drobna |
| G-03 | `Theme.kt` nie ustawia m.in. `onError`, `errorContainer`, `onErrorContainer`, `tertiaryContainer`, `onTertiaryContainer`, `inverseSurface`, `inverseOnSurface`, `inversePrimary`, `surfaceDim`, `surfaceBright` ani ról fixed. Zostają wartości domyślne `darkColorScheme()` | Role stosuje się w parach; snackbar używa ról inverse ([roles](https://m3.material.io/styles/color/roles)) | Uzupełnić role; propozycja wartości w sekcji 6 | motyw | istotna |
| G-04 | Kontener przycisku tonalnego `#1E2F66` ma 1,52:1 do tła i 1,38:1 do karty | Włączony przycisk: 3:1 z tłem, dla tonalnego mierzone od kontenera ([accessibility](https://m3.material.io/components/buttons/accessibility)). Policzyłem też domyślną ciemną parę M3 (`#4A4458` na `#141218`): 2,00:1, więc sam wzorzec Google też tego nie spełnia | Dla ważnych akcji `OutlinedButton` (liczy się etykieta) albo jaśniejszy `secondaryContainer`. Wartość zaproponuję przy ocenie palety | 76 plansz; w grupie A: A1, A6, A9 | istotna |
| G-05 | Listy w karcie z obrysem i dzielnikami | Specs: bazowa lista „Not recommended”, Overview: nadal dostępna. W kontenerze zalecane odstępy zamiast dzielników ([specs](https://m3.material.io/components/lists/specs), [guidelines](https://m3.material.io/components/lists/guidelines)) | `SegmentedListItem` (stabilny). Pytanie P-1 | w grupie A: A6, A7, A9; reszta po przeglądzie | istotna |
| G-06 | Pola obrysowane z narożnikiem 4 dp | Wariant bazowy jest wspierany, nowy ma 16 dp ([specs](https://m3.material.io/components/text-fields/specs)). Wybór obrysowanych jest uzasadniony: karta ma tylko 1,10:1 do tła | Zostawić `OutlinedTextField`; kształt 16 dp opcjonalnie, ale wszędzie tak samo | w grupie A: A2–A5; reszta po przeglądzie | zalecenie |

## 3. Uwagi według grup

### Grupa A – powitanie, konto, dane gościa

| ID | Plansza | Element | Co jest | Co mówi MD3 | Co zrobić w Compose | Waga |
|---|---|---|---|---|---|---|
| A-01 | A9 | Dialog „Zostawić dane gościa?” | Nieodwracalne „Usuń dane” obok „Zapytaj później”, w tym samym kolorze i bez drugiego potwierdzenia. Żaden przycisk nie odpowiada wprost na pytanie z tytułu | Jedna akcja potwierdzająca i jedna odrzucająca ([dialogs](https://m3.material.io/components/dialogs/guidelines)); opisać skutek i sposób cofnięcia ([writing](https://m3.material.io/foundations/content-design/style-guide/ux-writing-best-practices)). Także F-99 | `AlertDialog`: „Wróć” i „Zostaw dane”. Usuwanie w innym miejscu, z własnym dialogiem i przyciskiem w kolorze `error`. Pytanie P-2 | **krytyczna** |
| A-02 | A4, A5 | Pole „Hasło” | Podpowiedź tylko „Co najmniej 8 znaków.”; na A5 `haslo1234` bez błędu, choć nie ma wielkiej litery ani znaku specjalnego | Tekst błędu ma mówić, jak poprawić wpis ([text fields](https://m3.material.io/components/text-fields/guidelines)). Wymagania hasła: `CLAUDE.md` | `supportingText` z pełną regułą, po błędzie tylko brakujący warunek, `isError = true` | istotna |
| A-03 | A3, A5 | Pola z błędem | A3: „Nazwa użytkownika” jest czerwona, ale bez komunikatu. Pola hasła w błędzie (A3, A5) nie mają ikony błędu | Ikona błędu jako drugi sygnał ([guidelines](https://m3.material.io/components/text-fields/guidelines)); komunikat z rolą Alert ([accessibility](https://m3.material.io/components/text-fields/accessibility)) | Wspólny komunikat nad polami albo pod każdym; w `trailingIcon` hasła `Row` z ikoną błędu i `IconButton` | istotna |
| A-04 | A7 | Postęp | Pasek 62% i jednocześnie kręcący się wskaźnik przy pozycji listy | Jeden wskaźnik dla grupy, nie dla każdej czynności; jeden wariant dla procesu ([progress](https://m3.material.io/components/progress-indicators/guidelines)) | Zostawić `LinearProgressIndicator(progress = …)`; w liście tylko ikona i tekst „gotowe” / „czeka” | istotna |
| A-05 | A2–A5 | Układ formularza | Stała wysokość bez przewijania. Główny przycisk kończy się na 500–528 px z 844, linki leżą przy dolnej krawędzi, więc klawiatura je zasłoni | Obsługa 200% tekstu i przewijanie w pionie ([text resizing](https://m3.material.io/foundations/writing/text-resizing)); [wcięcia w Compose](https://developer.android.com/develop/ui/compose/system/insets) | `Scaffold` + `verticalScroll` + `imePadding()`. Dziś w kodzie aplikacji nie ma `imePadding` | istotna |
| A-06 | A4, A5 | Pola wymagane | Nic nie mówi, że wszystkie pola są wymagane | „All required fields must be clearly identified” ([guidelines](https://m3.material.io/components/text-fields/guidelines)) | Zdanie „Wszystkie pola są wymagane.” pod nagłówkiem | istotna |
| A-07 | A2–A5 | Nagłówek | Pasek 64 dp z samą strzałką, pod nim tytuł 28/36 i opis body medium | To układ medium flexible: tytuł headline medium, podtytuł label large ([app bars](https://m3.material.io/components/app-bars/guidelines)) | `MediumFlexibleTopAppBar(title, subtitle, navigationIcon)` | drobna |
| A-08 | A6–A9 | Górny pasek | Pusty pasek 64 dp, bez cofania. Nie wiadomo, co robi systemowe „wstecz” | Pusty pasek nie ma uzasadnienia w [app bars](https://m3.material.io/components/app-bars/guidelines). Zachowania „wstecz” na tym ekranie strona nie reguluje | Usunąć pusty pasek. `BackHandler`: na A6 jak „Nie teraz”, na A7 zablokowane do końca zapisu | drobna |
| A-09 | A7, A8 | Kolor sukcesu | „Gotowe” jest cyjanowe, A8 ma gradient, a token `success` `#3DDC97` nie jest użyty (na karcie 9,93:1) | Kolory przypisywać według znaczenia ([roles](https://m3.material.io/styles/color/roles)). Decyzja: zielony dla sukcesu, gradient tylko linia, logo, avatar | Ikona w `AwareColors.success`; pasek postępu w `primary`. Pytanie P-3 | drobna |
| A-10 | A7 | Tor paska postępu | `#1E2F66` na tle: 1,52:1, bez znacznika końca | Stop indicator jest wymagany, gdy tor ma mniej niż 3:1 ([progress](https://m3.material.io/components/progress-indicators/guidelines)) | Nie wyłączać `drawStopIndicator` | drobna |
| A-11 | A6, A9 | Ikona „Własne ćwiczenia” | Znak „+”, czyli zwykle „dodaj” | Ikona ma odpowiadać etykiecie ([lists](https://m3.material.io/components/lists/guidelines)) | Ikona ćwiczenia albo osoby ze sztangą, `contentDescription = null` | drobna |
| A-12 | A6, A7, A9 | Teksty | „swoje konto” w opisie i „moje konto” na przycisku; „Znaleźliśmy”, „Przenoszę” w pierwszej osobie | Nie mieszać form na jednym ekranie, unikać pierwszej osoby ([word choice](https://m3.material.io/foundations/content-design/style-guide/word-choice)) | „Masz dane z trybu gościa”, „Przenieś na konto”, „Przenoszenie danych” | drobna |
| A-13 | A9 | Przyciski dialogu przy 200% | W symulacji „Usuń dane” wychodzi poza ekran | Przy dużym tekście układać przyciski w pionie ([text resizing](https://m3.material.io/foundations/writing/text-resizing)) | Standardowy `AlertDialog` zamiast własnego `Row`; sprawdzić na emulatorze przy 200% | zalecenie |
| A-14 | A7 | Czas operacji | Ekran zakłada długie czekanie („Nie zamykaj aplikacji”), a dane przenosi lokalna baza | Do 200 ms bez wskaźnika, 200 ms–5 s loading indicator, powyżej 5 s pasek ([progress](https://m3.material.io/components/progress-indicators/guidelines)) | Jedna transakcja Room. Zmierzyć czas; jeśli jest krótki, przejść od razu do A8 | zalecenie |
| A-15 | A2–A5 | Brakujące stany | Nie ma stanu „trwa logowanie” | Wskaźnik kołowy może być w przycisku ([progress](https://m3.material.io/components/progress-indicators/guidelines)) | `Button(enabled = !loading)`, po 200 ms wskaźnik w przycisku | zalecenie |
| A-16 | A1 | Logo | Napis 44 px / 600 (nie ma go w skali z `tokens.json`); obok logo z etykietą „Logo AwareFit”, więc czytnik przeczyta nazwę dwa razy | Na otwartych stronach MD3 nie znalazłem zasad dla logotypu; uwaga niezweryfikowana | Całe logo jako jeden wektor z `contentDescription = "AwareFit"` | zalecenie |

## 4. Konflikty i pytania do rozstrzygnięcia

| ID | Sprawa | Rekomendacja |
|---|---|---|
| P-1 | Listy: strony Google podają sprzecznie, czy bazowa lista jest niezalecana | `SegmentedListItem`: jest stabilny i zgodny z nowszym opisem |
| P-2 | „Usuń dane” na A9 nie ma opisu w F-08 | Usunąć z tego dialogu |
| P-3 | Gradient: `tokens.json` dopuszcza go też na pasku postępu i dniach passy, `CLAUDE.md` tylko na linii, logo i avatarze | Trzymać się `CLAUDE.md` |
| P-4 | Rejestracja: F-04 i F-05 wymagają e-maila, imienia, nazwiska i płci, a A4 ma tylko nazwę i hasło | Zostawić A4, resztę uzupełniać w edycji profilu |
| P-5 | Błąd logowania: F-03 „Nieprawidłowy login lub hasło”, A3 „Nieprawidłowa nazwa użytkownika lub hasło.” | Wersja z A3, zgodna z etykietą pola |
| P-6 | „Pozostań zalogowany” (A2, A3) nie występuje w opisie F-03 | Potwierdzić, czy ma działać; jeśli nie, usunąć |

Brak jasnego motywu (`Theme_Support`) opiszę tu raz w pełnym raporcie.

## 7. Tabela pokrycia

Kod: odczytany plik i pomiar skryptem (czcionki, kontrast, cele, przepełnienia, także w wersji z Roboto). Obraz: obejrzany zrzut. Liczba uwag obejmuje sekcję 3, bez globalnych.

| Plansza | Tytuł | Kod | Obraz | Uwagi | ID |
|---|---|---|---|---|---|
| A1 | Powitanie | ✓ | ✓ | 1 | A-16 |
| A2 | Logowanie | ✓ | ✓ | 3 | A-05, A-07, A-15 |
| A3 | Logowanie – błąd | ✓ | ✓ | 4 | A-03, A-05, A-07, A-15 |
| A4 | Rejestracja | ✓ | ✓ | 5 | A-02, A-05, A-06, A-07, A-15 |
| A5 | Rejestracja – błędy walidacji | ✓ | ✓ | 6 | A-02, A-03, A-05, A-06, A-07, A-15 |
| A6 | Wykryto dane gościa | ✓ | ✓ | 3 | A-08, A-11, A-12 |
| A7 | Przenoszenie danych | ✓ | ✓ | 6 | A-04, A-08, A-09, A-10, A-12, A-14 |
| A8 | Dane przeniesione | ✓ | ✓ | 2 | A-08, A-09 |
| A9 | Nie teraz – potwierdzenie | ✓ | ✓ | 5 | A-01, A-08, A-11, A-12, A-13 |

Pozostałe 134 plansze: nieocenione.
