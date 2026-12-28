# AwareFit

Dziennik treningowy na Androida. Zapisuje treningi siłowe i pomiary ciała, a z historii liczy objętość, rekordy, szacowane 1RM i balans partii mięśniowych.

Projekt zaliczeniowy z przedmiotu *Programowanie Urządzeń Mobilnych* (Uniwersytet Rzeszowski).

**[Dokumentacja projektowa (PDF)](docs/AwareFit_dokumentacja_projektowa.pdf)**, jej źródła w LaTeX są w folderze [`Dokumentacja/`](Dokumentacja/).

Aplikacja działa bez internetu i bez serwera. Wszystkie dane są w bazie na telefonie. Interfejs jest po polsku.

## Zrzuty ekranu

Dane na zrzutach są przykładowe.

<p>
  <img src="docs/zrzuty/start.png" width="19%" alt="Ekran Start: tygodnie z rzędu, karta planu, objętość tygodniowa, waga i ostatnie rekordy">
  <img src="docs/zrzuty/plany.png" width="19%" alt="Zakładka Trening: system treningowy i plan dnia">
  <img src="docs/zrzuty/trening.png" width="19%" alt="Trwający trening: serie i minutnik przerwy">
  <img src="docs/zrzuty/progres.png" width="19%" alt="Progres: objętość tygodniowa i kalendarz">
  <img src="docs/zrzuty/historia.png" width="19%" alt="Historia treningów z sylwetkami partii">
</p>

## Co potrafi

- **Start:** powitanie, plan na dziś, tygodnie z rzędu z ostatnimi dniami, objętość tygodniowa, waga z trendem i ostatnie rekordy.
- **Trening:** pusty albo z planu. Zapis serii, stoper, minutnik przerwy z sygnałem także przy zablokowanym telefonie, wyniki z poprzedniego razu, zamiana, pomijanie i zmiana kolejności ćwiczeń, notatki, kalkulator talerzy na sztangę (z talerzy, które masz).
- **Plany:** plany dnia z ćwiczeniami, seriami i przerwami, przypisane do dni tygodnia i zebrane w systemy treningowe. Podgląd, które partie plan ćwiczy za mało albo za dużo.
- **Słownik ćwiczeń:** 326 ćwiczeń z partiami, instrukcją i rysunkami (15 jeszcze bez rysunku), wyszukiwarka i filtry, własne ćwiczenia ze zdjęciem.
- **Progres:** objętość tygodniowa, mapa mięśni z ostatnich 7 dni, kalendarz i passa, podsumowanie miesiąca, rekordy, wykres wybranego ćwiczenia, zmiany masy ciała i obwodów. Przy dodawaniu pomiaru podpowiedź na sylwetce, gdzie przyłożyć taśmę.
- **Historia:** lista treningów z filtrem miesiąca i dat, szczegóły, edycja i usuwanie.
- **Konto:** tryb gościa albo lokalne konto z hasłem, podsumowanie wszystkich treningów. Dane gościa można przenieść na konto od razu po zalogowaniu albo później z panelu „Konto”.
- **Ustawienia:** cel tygodniowy, sygnał końca przerwy, powiadomienia, przypomnienie o treningu, motyw ciemny, jasny albo jak w telefonie.

Działa na telefonach i tabletach (na szerokim ekranie menu jest z boku).

## Technologie

| Część | Użyte rozwiązanie |
|---|---|
| Język | Kotlin |
| Interfejs | Jetpack Compose, Material Design 3, Navigation Compose |
| Dane | SQLite przez Room |
| Rysunki | SVG wyświetlane przez Coil |
| Android | od 8.0 (API 26) |

Dokładne wersje bibliotek są w [libs.versions.toml](android/gradle/libs.versions.toml).

## Budowa

```
ekran (Compose) → ViewModel → repozytorium → DAO → baza SQLite
                      ↓
              obliczenia (domain/calc)
```

Kod jest w `android/app/src/main/java/pl/hedrzak/awarefit/`:

| Pakiet | Zawartość |
|---|---|
| `data` | baza, zapytania, repozytoria, pliki ze zdjęciami |
| `domain` | modele, obliczenia i sprawdzanie danych, bez zależności od ekranów |
| `ui` | ekrany pogrupowane tematycznie, wspólne elementy, motyw, nawigacja |
| `rest`, `reminder` | alarm końca przerwy i przypomnienie o treningu |

Kilka zasad, które tłumaczą resztę:

- Trwający trening zapisuje się w bazie po każdej zmianie, więc przetrwa zamknięcie aplikacji.
- Czas treningu i przerwy liczy się ze znaczników czasu, a nie z odliczania w tle.
- Rekordy, objętość i 1RM liczą się zawsze z zapisanych serii. Poprawka starego treningu poprawia też wyniki.
- Trening kopiuje dane z planu. Zmiana planu nie zmienia historii.
- Hasło konta jest zapisane tylko jako skrót.

### Baza danych

Jedna baza, 28 tabel: 13 to słownik ćwiczeń, 15 to dane użytkownika. Gotowy słownik jest dołączony do aplikacji i kopiowany przy pierwszym uruchomieniu. Opis tabel i schemat: [projekt_bazy.md](docs/projekt_bazy.md).

### Jak liczone są wyniki

- **Objętość:** ciężar × powtórzenia. Przy ćwiczeniach z masą ciała: (masa ciała + dodatek − asysta) × powtórzenia.
- **Szacowane 1RM:** wzór Wathena, tylko dla serii do 10 powtórzeń.
- **Rekord:** wynik lepszy od wszystkich wcześniejszych. Pierwsze wykonanie ćwiczenia jest punktem odniesienia, a nie rekordem.
- **Balans partii:** partia główna liczy się jako cała seria, drugorzędna jako pół.

## Uruchomienie

1. Otwórz folder `android/` w Android Studio.
2. Zainstaluj SDK Androida 37, jeśli Android Studio o to poprosi.
3. Wybierz telefon albo emulator z Androidem 8.0 lub nowszym i kliknij **Run**.

Z wiersza poleceń (Windows, w folderze `android/`, wymagana Java 17 lub nowsza; JDK 25 do budowania Gradle pobierze sam):

```powershell
.\gradlew.bat assembleDebug
```

Plik instalacyjny powstaje w `android/app/build/outputs/apk/debug/`.

## Testy

Testy obliczeń i reguł, bez telefonu:

```powershell
.\gradlew.bat testDebugUnitTest
```

Testy bazy i całych ścieżek przez ekrany, na podłączonym telefonie lub emulatorze:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

**Uwaga:** to polecenie odinstalowuje po sobie aplikację razem z jej danymi. Używaj go na emulatorze albo urządzeniu bez własnych treningów.

Kontrola kodu:

```powershell
.\gradlew.bat lintDebug
```

## Foldery

| Folder | Zawartość |
|---|---|
| `android/` | aplikacja |
| `baza/` | źródło słownika ćwiczeń i skrypty, które budują z niego bazę |
| `docs/` | [lista funkcji](docs/AwareFit_funkcjonalnosci.md), [wymagania](docs/wymagania/AwareFit_wymagania.md), [projekt bazy](docs/projekt_bazy.md), [zasady wyglądu](docs/zasady_ui.md), [pierwotny projekt ekranów](docs/ekrany/README.md) i dwa opisy PDF z początku projektu |
| `Dokumentacja/` | źródła dokumentacji projektowej (LaTeX, diagramy, zrzuty) |
| `assets/logo/` | logo |

## Źródła i licencje

Rysunki ćwiczeń pochodzą z projektów Everkinetic i Workout Guide (CC BY-SA 4.0), sylwetka z body-muscles (Apache 2.0), a czcionka to Poppins (SIL OFL 1.1). Pełna lista z odnośnikami jest w aplikacji: Konto → Ustawienia → O aplikacji → Źródła i licencje, oraz w [bibliografii](baza/dokumentacja/AwareFit_bibliografia.md).
