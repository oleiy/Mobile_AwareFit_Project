# AwareFit – plan zadań rdzenia (poziom 1)

Rdzeń gotowy do **30.12.2026**. Zakres i kolejność poziomów: `CLAUDE.md`. Model danych: `model_danych.md`.

Każdy etap kończy się działającą aplikacją na emulatorze. Następny zaczynamy, gdy warunki „gotowe” są spełnione.

## Przed etapem 0

- Zaakceptowane technologie, folder aplikacji i nazwa pakietu.
- `CLAUDE.md` w folderze aplikacji z zasadami kodu i poleceniami budowania (powstaje razem z etapem 0).

## Etapy

### 0. Próba techniczna (20–21.12)
Pusta aplikacja, odczyt gotowej bazy, jeden rysunek ćwiczenia.

Gotowe, gdy:
- [x] aplikacja uruchamia się na emulatorze,
- [x] pokazuje nazwę ćwiczenia z `awarefit.db` i jego rysunek,
- [x] dodanie nowej tabeli (migracja 1 → 2) nie psuje słownika ani zapisanych danych.

### 1. Fundament (21–22.12) · F-02
Motyw, dolna nawigacja, wszystkie tabele z modelu, użytkownik-gość.

Gotowe, gdy:
- [x] cztery zakładki przełączają się i mają kolory z `tokens.json`,
- [x] gość powstaje raz, przy pierwszym uruchomieniu,
- [x] baza zawiera wszystkie tabele z `model_danych.md`.

### 2. Słownik i wybór ćwiczenia (22–23.12) · F-34, F-35, F-94
Lista, wyszukiwarka, filtr partii i funkcji, szczegóły, źródła i licencje.

Gotowe, gdy:
- [x] można wyszukać i przefiltrować ćwiczenie, także po kilku partiach naraz,
- [x] widać instrukcję, wskazówkę, partie i rysunki, a braki są opisane jako „brak”,
- [x] ekran źródeł i licencji pokazuje dane z tabeli `attribution`.

### 3. Trening: serie i zapis (23–25.12) · F-33, F-36, F-38, F-39, F-41, F-42, F-51–53
Pusty trening, tabele serii dla 7 trybów, podsumowanie, zapis.

Gotowe, gdy:
- [ ] da się zapisać trening z ćwiczeniami w różnych trybach,
- [ ] zapisują się tylko zatwierdzone serie; ćwiczenie bez takiej serii nie trafia do historii,
- [ ] pustego treningu nie można zapisać,
- [ ] pusty trening wymaga nazwy.

### 4. Liczniki i ciągłość (25–26.12) · F-16, F-37, F-58–62, F-100
Stoper, przerwa z dźwiękiem, wibracją i powiadomieniem, „Poprzednio”, baner sesji.

Gotowe, gdy:
- [ ] po zamknięciu i ponownym otwarciu aplikacji trening i czas się zgadzają,
- [ ] koniec przerwy słychać i widać przy zablokowanym telefonie,
- [ ] bez zgody na powiadomienia aplikacja działa normalnie,
- [ ] „Poprzednio” pokazuje wynik z ostatniego treningu z tym ćwiczeniem.

### 5. Systemy i plany (26–28.12) · F-19–30, F-43–46, F-48
Tworzenie systemów i planów, trening z planu. Bez duplikowania, balansu i zmiany kolejności.

Gotowe, gdy:
- [ ] można utworzyć system, plan w nim i plan bez systemu,
- [ ] trening z planu ma jego serie, cele i przerwy,
- [ ] edycja lub usunięcie planu nie zmienia historii.

### 6. Historia i Start (29.12) · F-09, F-13–15, F-68, F-69, F-71, F-73
Lista treningów, szczegóły, usuwanie, prosty Start.

Gotowe, gdy:
- [ ] zapisany trening widać w historii z tabelami serii,
- [ ] usunięcie pyta o potwierdzenie,
- [ ] Start pokazuje „Plan na dziś” albo jego brak i pozwala zacząć pusty trening.

### 7. Sprawdzenie rdzenia (30.12)
Gotowe, gdy:
- [ ] przejście od planu do historii działa bez błędów,
- [ ] testy jednostkowe obliczeń (objętość, czas przerwy, szacowany czas planu) przechodzą.

## Obowiązuje w każdym etapie

F-95–99: motyw, status jako ikona + tekst + kolor, cele dotykowe min. 48 dp, stany puste, potwierdzenia usuwania.

## Uwagi

- Terminy są napięte i obejmują święta. Po rdzeniu zostaje 31.12–6.01 na poziomy 2 i 3.
- W rdzeniu nie ma „Usuń z treningu” (F-47 jest w poziomie 2). Ćwiczenie dodane przez pomyłkę po prostu nie zapisze się bez zatwierdzonych serii.
