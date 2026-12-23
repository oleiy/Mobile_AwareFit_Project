# AwareFit – model danych (zaakceptowany 19.12.2026)

Jedna baza Room, startująca z `awarefit.db`. Model obejmuje wszystkie poziomy wdrożenia.

## Zasady ogólne

- Istniejące tabele słownika zostają bez zmian. Nowe tabele dochodzą migracją (wersja 1 → 2).
- Wartości zapisujemy w jednych jednostkach: ciężar w kg, dystans w metrach, czas w sekundach, daty w milisekundach.
- Rekordów, objętości, 1RM, passy i balansu **nie zapisujemy**, liczymy je z serii.
- `owner_user_id` mają tylko tabele nadrzędne. Podrzędne dziedziczą właściciela i znikają razem z rodzicem (kaskada).

## Powiązania

```
user ─┬─ user_settings (1:1)
      ├─ measurement
      ├─ exercise_preference ── exercise
      ├─ exercise (własne)
      ├─ training_system ── plan ── plan_exercise ── plan_set
      ├─ plan (bez systemu)
      └─ workout ── workout_exercise ── workout_set
```

## Nowe tabele

`?` oznacza pole, które może być puste.

### user
| Pole | Uwagi |
|---|---|
| id | numer |
| is_guest | gość to jeden zwykły wiersz |
| username? | 3–20 znaków, unikalna bez względu na wielkość liter |
| password_hash?, password_salt? | skrót PBKDF2, nigdy samo hasło |
| email?, first_name?, last_name?, gender? | z edycji profilu |
| created_at | |

### app_state (jeden wiersz)
`current_user_id`: kto jest teraz zalogowany.

### user_settings
| Pole | Uwagi |
|---|---|
| user_id | |
| weekly_goal | 1–7, domyślnie 3 |
| selected_system_id? | puste = „Bez systemu” |
| rest_signal | sygnał końca przerwy |
| notifications_enabled | lista powiadomień później |

### measurement
`id, owner_user_id, measured_at, weight_kg?, height_cm?, chest_cm?, waist_cm?, biceps_cm?, thigh_cm?, hips_cm?, neck_cm?`

Wszystkie wartości opcjonalne, ale przynajmniej jedna wypełniona. Bez edycji i usuwania.

### training_system
`id, owner_user_id, name (≤40, unikalna u właściciela), description? (≤200), created_at`

### plan
`id, owner_user_id, system_id?, name, weekday? (1–7), position`

Usunięcie systemu usuwa jego plany.

### plan_exercise
`id, plan_id, exercise_id, position, rest_seconds?, note? (≤500)`

Puste `rest_seconds` oznacza: domyślna użytkownika dla ćwiczenia, a gdy jej nie ma, 3:00.

### plan_set
`id, plan_exercise_id, position, reps_min?, reps_max?, rir?, duration_seconds?, distance_m?`

Ćwiczenia na czas i dystans używają jednej wartości docelowej.

### workout
| Pole | Uwagi |
|---|---|
| id, owner_user_id | |
| status | trwający albo zapisany; najwyżej jeden trwający na użytkownika |
| title? (≤60) | wymagany przy zapisie |
| note? (≤500) | |
| plan_id? | tylko do „Zapisz zmiany w planie”; usunięcie planu czyści pole |
| system_name? | kopia nazwy, więc usunięcie lub zmiana systemu nie rusza historii |
| started_at | |
| elapsed_seconds, running_since? | stoper; puste `running_since` = wstrzymany |
| rest_ends_at? | trwająca przerwa |

### workout_exercise
`id, workout_id, exercise_id, position, plan_exercise_id?, rest_seconds?, note?, is_skipped`

- puste `plan_exercise_id`: ćwiczenie dodane w trakcie,
- inne ćwiczenie niż w powiązanej pozycji planu: zamienione.

### workout_set
| Pole | Uwagi |
|---|---|
| id, workout_exercise_id, position | |
| is_done | niezatwierdzone serie usuwamy przy zapisie treningu |
| weight_kg? | w trybie 5: dodatkowy ciężar |
| assist_kg? | tylko tryb 5 |
| reps?, duration_seconds?, distance_m?, rir? | |
| target_reps_min?, target_reps_max?, target_rir?, target_duration_seconds?, target_distance_m? | kopia celu z planu |

### exercise_preference
`user_id, exercise_id, rest_seconds` (domyślna przerwa z okna M6).

## Własne ćwiczenia

- Zapisywane w istniejącej tabeli `exercise` z `owner_user_id`; partie w `exercise_muscle`.
- Numery od **1 000 000**, żeby przyszłe ćwiczenia ze słownika nie trafiły na zajęty numer.
- Usunięcie przez użytkownika tylko archiwizuje (`is_archived`), bo historia z nich korzysta.

## Przeniesienie danych gościa

Zmieniamy `owner_user_id` na numer konta. Dane konta zostają, dane gościa są dopisywane.

## Do potwierdzenia w próbie technicznej

Room musi przyjąć istniejące tabele bez zmian (m.in. `id INTEGER PRIMARY KEY` bez `NOT NULL`). Tego jeszcze nie sprawdzono.

## Rozstrzygnięcia

- **Ta sama nazwa systemu** u gościa i na koncie przy przenoszeniu: system gościa dostaje dopisek „(2)”.
- **Trwający trening** i u gościa, i na koncie: zostaje trening konta, trening gościa zostaje u gościa.
- **Dzień tygodnia w planie** jest opcjonalny; plan bez dnia nie pojawia się jako „Plan na dziś”.
