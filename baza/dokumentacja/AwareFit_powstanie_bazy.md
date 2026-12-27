# Jak powstała baza ćwiczeń AwareFit z udziałem AI

Autor projektu: Oliwier Hędrzak. Narzędzie: Claude (Anthropic) w Claude Code; w końcowej części prac model Claude Sonnet 5.5. Główne prace nad bazą: 2026-12-19.

## Podział ról

- **Autor:** wybrał zakres i źródło, podejmował decyzje, poprawiał propozycje i zatwierdzał każdą partię tagów.
- **AI:** przeglądało źródła, proponowało strukturę i tagi, pisało teksty i skrypty, sprawdzało spójność danych.

## Etapy

| Etap | Co zrobiło AI | Kontrola autora |
|---|---|---|
| Wybór źródła | przejrzało Workout Guide i policzyło, co da się wykorzystać | decyzja o źródle i zakresie |
| Model danych | zaproponowało tabele SQLite, funkcje mięśni i źródła do nich | zatwierdzony |
| Import | napisało `importuj.py` | zatwierdzone tabele przeliczeń |
| Tagowanie | proponowało tagi partiami i warianty ćwiczeń | każda partia poprawiona i zatwierdzona |
| Instrukcje | napisało kroki i wskazówki do wszystkich ćwiczeń, obejrzało rysunki, 83 porównało z Everkinetic | zatwierdzony format; treść **bez przeglądu autora** |
| Obrazy | pobrało rysunki, znalazło sylwetkę, przygotowało 16 obrazków | zatwierdzone obrazki i kolor |
| Baza | napisało `eksportuj.py` i `miesnie.py`, dodało stałe numery ćwiczeń | zgoda na każdy etap |

## Przykłady poprawek autora

- Dwie funkcje dla wyciskań na skosie i inna funkcja dla dipów na klatkę.
- Rozróżnienie partii głównych w wiosłowaniach zależnie od chwytu.
- Dwie równe partie dla martwych ciągów rumuńskich.
- Dodane brakujące warianty, m.in. maszyny, Smith, bayesian curl, dipy na maszynie.
- Regiony tricepsa w prostowaniach na wyciągu.

## Jak sprawdzano dane

- Skrypt eksportu przerywa budowę, gdy ćwiczenie ma złą partię, funkcję, region albo brak nazwy.
- Sprawdzono spójność kluczy w bazie oraz to, że każda liczona funkcja ma ćwiczenie.
- Pobrane rysunki porównano z sumami kontrolnymi repozytorium i sprawdzono pod kątem skryptów.

## Błędy wykryte po drodze

- Część rysunków źródłowych nie pasowała do nazwy: z 6 ćwiczeń je usunięto, przy 2 chwyt prawdopodobnie się nie zgadza.
- Nazwy mięśni w źródłowej sylwetce były miejscami błędne; kawałki przypisano ręcznie, na podstawie położenia. Górny kawałek pleców jest podzielony: najszerszy grzbietu sięga do tylnej części barku (27.12.2026).
- AI myliło się w liczbach i raz zdublowało ćwiczenie (deska kopenhaska); poprawiono.

## Ograniczenia

- Instrukcje powstały z ogólnej wiedzy modelu o technice, nie z literatury. Przejrzyj je przed oddaniem aplikacji.
- Publikacje czytano głównie w abstraktach i automatycznych streszczeniach.
- Tagi to ocena jakościowa, niezweryfikowana przez trenera ani fizjoterapeutę.
- Przed oddaniem projektu sprawdź, jak uczelnia każe opisywać użycie AI.
