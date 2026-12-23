# AwareFit: źródła bazy ćwiczeń

Stan na 2026-12-19. Numery pozycji są te same co w `Bibliografia_i_zrodla.md` pracy inżynierskiej (tam są też wpisy BibTeX), więc odwołania w `AwareFit_baza_cwiczen.md` pasują. Artykuły czytano głównie w abstraktach lub przez automatyczne streszczenia stron; przed zacytowaniem trzeba je przeczytać w oryginale.

## 1. Skąd pochodzą dane

| Element | Źródło | Jak użyte | Licencja |
|---|---|---|---|
| Lista ćwiczeń (nazwy angielskie, sprzęt, mięśnie, typ) | Workout Guide (39) | import skryptem `importuj.py` z `manifest.json`; 302 ćwiczenia, bez rozciągania 288, po usunięciu 12 zostało 276 | kod MIT |
| 50 wariantów | własne (propozycje AI i autora) | dopisane przy tagowaniu do `warianty.csv` | – |
| Polskie nazwy | własne (AI, poprawki autora) | – | – |
| Rysunki ćwiczeń (828 plików SVG) | Workout Guide (39), część na podstawie Everkinetic (38) | pobrane bez zmian, commit aac599224bb9 | CC BY-SA 4.0 |
| Instrukcje i wskazówki | napisane przez AI; 83 porównane z Everkinetic (54) | tekst nie został skopiowany | własne |
| Obrazki 16 partii | sylwetka body-muscles (53) | przerobione skryptem `miesnie.py`, kolor #00B9F0 | Apache 2.0 |

Atrybucja każdego obrazka jest w tabeli `attribution` w `awarefit.db`; aplikacja powinna mieć ekran ze źródłami. Plików LICENSE i ATTRIBUTION repozytorium Workout Guide nie przeczytano w całości: warto to zrobić przed publikacją aplikacji. Obrazki partii mają `LICENSE` i `NOTICE` obok siebie. To nie jest porada prawna.

## 2. Jak opisano tagi

1. **Import automatyczny.** `importuj.py` przeliczył sprzęt, mięśnie i sposób zapisu z nazw Workout Guide na nasze (tabele w `AwareFit_baza_cwiczen.md`, punkt 4).
2. **Tagowanie partiami.** AI proponowało w tabeli nazwę, funkcję, wzorzec ruchowy, mięśnie i region; autor poprawiał i zatwierdzał, a dopiero potem dane trafiały do CSV.
3. **Partie:** 16 mięśni. Jedna partia główna (waga 1), pozostałe drugorzędne (0,5). Wyjątki: wiosłowania szerokie lub nachwytem i martwe ciągi rumuńskie mają dwie partie główne. Liczenie serii pośredniej jako 0,5 wspiera poz. 7 (preprint).
4. **Funkcje mięśni:** 30 liczonych, zwykle jedna na ćwiczenie, najwyżej dwie. Podstawa: poz. 44–49. Kryterium „liczona” to własna reguła.
5. **Regiony:** ustalane ręcznie (poz. 1–4 i 50); AwareFit ich na razie nie używa.
6. **Wzorzec, sprzęt, sposób zapisu:** własne słowniki. Pliometrię pominięto. Zasady ogólne: `Zasady_tagowania_cwiczen.md` (pisane dla pracy; AwareFit używa ich części).

### Gdzie przypisania nie wynikają ze źródeł

- Prostowania ramion na wyciągu mają region „głowa długa” z decyzji autora; poz. 2 wskazuje, że głowa długa rośnie mocniej przy ramieniu nad głową.
- Martwy ciąg na prostych nogach jest skierowany na tylną grupę uda z decyzji autora; poz. 51 (EMG) tego nie potwierdza.
- Zgięcie ramienia (klatka, bark przód) czeka na potwierdzenie anatomiczne; odwodzenie poziome (bark tył) i funkcje „anti” nie mają źródła, to konwencja treningowa.
- Pozostałe regiony i mięśnie drugorzędne to ocena na podstawie ogólnej wiedzy. EMG nie jest dowodem przyrostu (poz. 8).

## 3. Pozycje bibliograficzne

### Dane, obrazy, instrukcje

#### 39. Workout Guide: rysunki SVG oparte na Everkinetic

bryllim. (b.d.). *workout-guide* [Zbiór danych i aplikacja]. GitHub. https://github.com/bryllim/workout-guide

- Typ: około 302 ćwiczeń po 3 klatki w SVG. Według plików repozytorium kod jest na MIT, a rysunki na CC BY-SA 4.0; część klatek jest wektoryzowana z rysunków Everkinetic.
- Uwaga: zasady dotyczące zmian obrazów i atrybucji jak w pozycji 38. Dane pochodzą ze streszczeń stron repozytorium i trzeba je potwierdzić w plikach LICENSE i ATTRIBUTION.
- Dostęp 2026-12-18: przejrzany pełny plik `packages/workout-guide/manifest.json` i README (302 ćwiczenia, 906 klatek SVG) oraz galeria https://bryllim.github.io/workout-guide/. Plików LICENSE i ATTRIBUTION w tym dniu nie czytano.

#### 38. Everkinetic: rysunki ćwiczeń

Everkinetic. (b.d.). *Everkinetic data* [Zbiór danych]. GitHub. https://github.com/everkinetic/data

- Typ: zbiór danych i rysunków ćwiczeń (około 293 ćwiczeń, po dwie pozy); README wskazuje jako podstawę serwis everkinetic.com autorstwa Grega Priday'a.
- Licencja: plik LICENSE.md w repozytorium to CC BY-SA 4.0. Inne repozytorium (OpenTraining) podaje dla obrazów CC BY-SA 3.0. Wersję trzeba potwierdzić przed napisaniem atrybucji.
- Uwaga: serwis everkinetic.com był niedostępny podczas sprawdzania. Licencja CC BY-SA wymaga podania autora i licencji, a przeróbki trzeba udostępnić na tych samych warunkach. To nie jest porada prawna.

#### 54. Instrukcje Everkinetic

Everkinetic. (b.d.). *data* [zbiór danych]. GitHub. https://github.com/everkinetic/data

- Licencja CC BY-SA 4.0. Dostęp: 2026-12-19.
- Posłużył tylko do porównania techniki; tekstu nie skopiowano.

#### 53. Sylwetka z mięśniami

Vulović, I. (2024). *body-muscles* [kod źródłowy]. GitHub. https://github.com/vulovix/body-muscles

- Licencja Apache 2.0 (pliki `LICENSE` i `NOTICE`). Pochodzenie samego rysunku nie jest opisane.
- Użyte: `muscles.front.ts`, `muscles.back.ts`. Dostęp: 2026-12-19.

### Funkcje mięśni

#### 44. Funkcje mięśni: podręcznik anatomii

Betts, J. G., Young, K. A., Wise, J. A., Johnson, E., Poe, B., Kruse, D. H., Korol, O., Johnson, J. E., Womble, M., i DeSaix, P. (2022). *Anatomy and physiology 2e* (rozdz. 11.3–11.6). OpenStax. https://openstax.org/books/anatomy-and-physiology-2e/pages/11-5-muscles-of-the-pectoral-girdle-and-upper-limbs

- Typ: otwarty podręcznik akademicki, licencja CC BY-NC-SA 4.0; dostęp 2026-12-19.
- Uwaga: nie dzieli mięśnia naramiennego na części i nie opisuje osobno głowy długiej tricepsa; w tabelach ruchów mięśni biodra są niespójności (np. pośladkowy mały, grzebieniowy).

#### 45. Ramiona sił mięśni barku: przegląd systematyczny

Hik, F., i Ackland, D. C. (2019). The moment arms of the muscles spanning the glenohumeral joint: A systematic review. *Journal of Anatomy, 234*(1), 1–15. https://doi.org/10.1111/joa.12903

- Wniosek z abstraktu: klatka i najszerszy grzbietu mają duży udział w przywodzeniu ramienia, najszerszy także w wyproście.

#### 46. Ramiona sił przy rotacji ramienia

Ackland, D. C., i Pandy, M. G. (2011). Moment arms of the shoulder muscles during axial rotation. *Journal of Orthopaedic Research, 29*(5), 658–667. https://doi.org/10.1002/jor.21269

- Badanie na zwłokach. Wniosek z abstraktu: klatka i najszerszy grzbietu rotują ramię do wewnątrz.

#### 47. Ramiona sił prostowników biodra

Németh, G., i Ohlsén, H. (1985). In vivo moment arm lengths for hip extensor muscles at different angles of hip flexion. *Journal of Biomechanics, 18*(2), 129–140. https://doi.org/10.1016/0021-9290(85)90005-3

- Wniosek z abstraktu: pośladkowy wielki, mięśnie kulszowo-goleniowe i przywodziciel wielki prostują biodro.

#### 48. Przywodziciel wielki jako prostownik biodra

Takahashi, K., Tozawa, H., Kawama, R., i Wakahara, T. (2025). Redefining muscular action: Human "adductor" magnus is designed to act primarily for hip "extension" rather than adduction in living young individuals. *Journal of Applied Physiology, 138*(4), 1088–1099. https://doi.org/10.1152/japplphysiol.00600.2024

- Badanie obrazowe 15 młodych dorosłych.

#### 49. Deska: aktywność mięśni brzucha

Schoenfeld, B. J., Contreras, B., Tiryaki-Sonmez, G., Willardson, J. M., i Fontana, F. (2014). An electromyographic comparison of a modified version of the plank with a long lever and posterior tilt versus the traditional plank exercise. *Sports Biomechanics, 13*(3), 296–306. https://doi.org/10.1080/14763141.2014.942355

- Badanie EMG; pokazuje aktywność brzucha w desce, nie definiuje funkcji „antywyprost” (to przyjęta konwencja treningowa).

### Regiony i decyzje o konkretnych ćwiczeniach

#### 1. Uginanie nóg siedząc i leżąc

Maeo, S., Huang, M., Wu, Y., Sakurai, H., Kusagawa, Y., Sugiyama, T., Kanehisa, H., & Isaka, T. (2021). Greater hamstrings muscle hypertrophy but similar damage protection after training at long versus short muscle lengths. *Medicine & Science in Sports & Exercise, 53*(4), 825–837. https://doi.org/10.1249/MSS.0000000000002523

- Typ: artykuł w czasopiśmie, badanie eksperymentalne (online 2020)
- PMID: 33009197; PMCID: PMC7969179
- Pełny tekst: https://pmc.ncbi.nlm.nih.gov/articles/PMC7969179
- Wniosek: po 12 tygodniach cała tylna grupa uda urosła bardziej przy uginaniu siedząc (ok. 14%) niż leżąc (ok. 9%); krótka głowa dwugłowego podobnie.

#### 2. Prostowanie łokcia nad głową

Maeo, S., Wu, Y., Huang, M., Sakurai, H., Kusagawa, Y., Sugiyama, T., Kanehisa, H., & Isaka, T. (2023). Triceps brachii hypertrophy is substantially greater after elbow extension training performed in the overhead versus neutral arm position. *European Journal of Sport Science, 23*(7), 1240–1250. https://doi.org/10.1080/17461391.2022.2100279

- Typ: artykuł w czasopiśmie, badanie eksperymentalne (online 2022)
- PMID: 35819335
- Wniosek: głowa długa urosła o 28,5% wobec 19,6%, a cały triceps o 19,9% wobec 13,9% na korzyść pozycji nad głową.

#### 3. Wyciskanie płasko i na skosie

Chaves, S. F. N., Rocha-Júnior, V. A., Encarnação, I. G. A., Martins-Costa, H. C., Freitas, E. D. S., Coelho, D. B., Franco, F. S. C., Loenneke, J. P., Bottaro, M., & Ferreira-Júnior, J. B. (2020). Effects of horizontal and incline bench press on neuromuscular adaptations in untrained young men. *International Journal of Exercise Science, 13*(6), 859–872. https://doi.org/10.70252/FDNB1158

- Typ: artykuł w czasopiśmie, badanie z losowym podziałem na grupy
- PMID: 32922646; PMCID: PMC7449336
- Pełny tekst: https://pmc.ncbi.nlm.nih.gov/articles/PMC7449336
- Wniosek: skos dał większy przyrost grubości tylko w najwyższym z trzech mierzonych miejsc klatki; uczestnicy niewytrenowani, 8 tygodni.

#### 4. Wspięcia na palce stojąc i siedząc

Kinoshita, M., Maeo, S., Kobayashi, Y., Eihara, Y., Ono, M., Sato, M., Sugiyama, T., Kanehisa, H., & Isaka, T. (2023). Triceps surae muscle hypertrophy is greater after standing versus seated calf-raise training. *Frontiers in Physiology, 14*, Article 1272106. https://doi.org/10.3389/fphys.2023.1272106

- Typ: artykuł w czasopiśmie, badanie eksperymentalne
- PMID: 38156065; PMCID: PMC10753835
- Wniosek: mięsień brzuchaty łydki urósł wyraźnie bardziej przy wspięciach stojąc; płaszczkowaty podobnie.

#### 50. Skos ławki a pobudzenie części klatki

Coratella, G., Tornatore, G., Longo, S., Esposito, F., & Cè, E. (2020). Specific prime movers' excitation during free-weight bench press variations and chest press machine in competitive bodybuilders. *European Journal of Sport Science, 20*(5), 571–579. https://doi.org/10.1080/17461391.2019.1655101

- Badanie EMG, 10 zawodników kulturystyki.
- Wniosek z abstraktu: część mostkowo-żebrowa pracowała podobnie na skosie ujemnym i płasko, a mocniej niż na skosie dodatnim. EMG nie mówi wprost o przyroście mięśnia (poz. 8).

#### 51. Martwy ciąg rumuński i na prostych nogach

Coratella, G., Tornatore, G., Longo, S., Esposito, F., & Cè, E. (2022). An electromyographic analysis of Romanian, step-Romanian, and stiff-leg deadlift: Implication for resistance training. *International Journal of Environmental Research and Public Health, 19*(3), 1903. https://doi.org/10.3390/ijerph19031903

- Badanie EMG, 10 zawodników kulturystyki, 80% 1RM. PMCID: PMC8835508.
- Wniosek z abstraktu: w fazie unoszenia rumuński mocniej pobudzał mięsień półścięgnisty, a na prostych nogach pośladkowy wielki. EMG nie mówi wprost o przyroście mięśnia (poz. 8).

#### 52. Górne i dolne włókna pośladka wielkiego

Rani, B., Sharma, S., Berwal, P., Shree, R., & Dhillon, M. S. (2023). A novel wall touch-single limb stance exercise for dynamic activation of gluteus maximus: A cross sectional study. *Journal of Orthopaedics, 41*, 33–38. https://doi.org/10.1016/j.jor.2023.05.005

- Badanie EMG, 24 zdrowe osoby, ćwiczenia rehabilitacyjne. PMCID: PMC10244890.
- Wniosek z abstraktu: wejścia na podwyższenie i przysiad jednonóż przy ścianie nie różnicowały górnych i dolnych włókien; robiło to tylko nowe ćwiczenie opisane przez autorów.

### Liczenie serii i ograniczenia EMG

#### 7. Objętość treningowa i częstotliwość

Pelland, J. C., Remmert, J. F., Robinson, Z. P., Hinson, S. R., & Zourdos, M. C. (2026). The resistance training dose response: Meta-regressions exploring the effects of weekly volume and frequency on muscle hypertrophy and strength gains. *Sports Medicine, 56*(2), 481–505. https://doi.org/10.1007/s40279-025-02344-w

- Typ: artykuł w czasopiśmie, meta-regresja (online 2025)
- Przeczytana wersja: preprint, Pelland, J., Remmert, J., Robinson, Z., Hinson, S., & Zourdos, M. (2024). SportRxiv. https://doi.org/10.51224/SRXIV.460
- Wniosek (z preprintu): liczenie serii pośredniej jako 0,5 pasowało do danych lepiej niż jako 1 lub 0.
- Uwaga: w pracy cytować wersję z czasopisma po sprawdzeniu, czy wyniki zgadzają się z preprintem.

#### 8. EMG a hipertrofia

Vigotsky, A. D., Halperin, I., Trajano, G. S., & Vieira, T. M. (2022). Longing for a longitudinal proxy: Acutely measured surface EMG amplitude is not a validated predictor of muscle hypertrophy. *Sports Medicine, 52*(2), 193–199. https://doi.org/10.1007/s40279-021-01619-2

- Typ: artykuł w czasopiśmie, praca przeglądowa
- Wersja autorska: https://iris.polito.it/handle/11583/2957257
- Wniosek: doraźna amplituda EMG nie jest zwalidowanym predyktorem przyrostu mięśni.

## Rozważone i niewykorzystane

free-exercise-db i wrkout/exercises.json (niejasne pochodzenie zdjęć), wger (różne licencje i styl opisów), MuscleMap, muscle_map i react-native-body-highlighter (brak części z 16 partii), generowanie obrazków przez AI.
