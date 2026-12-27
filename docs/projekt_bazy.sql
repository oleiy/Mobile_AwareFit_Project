-- AwareFit: pełny schemat bazy (28 tabel). Zaakceptowany 23.12.2026, opis w projekt_bazy.md.
-- Wersje 2–4 (25–26.12.2026) tylko dopisują pola, a wersja 5 (27.12.2026) tworzy od nowa tabelę measurement (talia).
-- Starsza baza dostaje zmiany przez migracje w AppDatabase.kt.
-- Czas: milisekundy UTC. Tak/nie: 0/1. Kolejność (position): od 0.
-- CHECK pilnuje tylko reguł, które się nie zmienią. Limity znaków i zakresy z ekranów sprawdza kod.

-- ===== 1. SŁOWNIK (tylko do odczytu) =====

CREATE TABLE attribution (
    id INTEGER PRIMARY KEY NOT NULL,
    author TEXT NOT NULL,
    license TEXT NOT NULL,
    license_url TEXT NOT NULL,
    source_url TEXT NOT NULL,
    changes TEXT
);

-- NOWA: 14 partii widocznych na ekranach (trzy części barku to jedna partia).
CREATE TABLE muscle_group (
    id INTEGER PRIMARY KEY NOT NULL,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL,
    is_lower_body INTEGER NOT NULL CHECK (is_lower_body IN (0, 1)),
    sort_order INTEGER NOT NULL,
    target_sets_min INTEGER NOT NULL,          -- cel tygodniowy; cel dnia to połowa
    target_sets_max INTEGER NOT NULL,
    image_path TEXT NOT NULL,
    attribution_id INTEGER NOT NULL REFERENCES attribution(id),
    CHECK (target_sets_min <= target_sets_max)
);

-- ZMIANA: dochodzi group_id; cele serii i obrazek przechodzą do muscle_group.
CREATE TABLE muscle (
    id INTEGER PRIMARY KEY NOT NULL,
    group_id INTEGER NOT NULL REFERENCES muscle_group(id),
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL,
    sort_order INTEGER NOT NULL
);

CREATE TABLE muscle_region (
    id INTEGER PRIMARY KEY NOT NULL,
    muscle_id INTEGER NOT NULL REFERENCES muscle(id),
    name_pl TEXT NOT NULL,
    UNIQUE (muscle_id, name_pl)
);
CREATE UNIQUE INDEX idx_muscle_region_muscle ON muscle_region(id, muscle_id);

CREATE TABLE movement (
    id INTEGER PRIMARY KEY NOT NULL,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL
);

CREATE TABLE muscle_function (
    id INTEGER PRIMARY KEY NOT NULL,
    muscle_id INTEGER NOT NULL REFERENCES muscle(id),
    movement_id INTEGER NOT NULL REFERENCES movement(id),
    in_awarefit INTEGER NOT NULL CHECK (in_awarefit IN (0, 1)),
    in_thesis INTEGER NOT NULL CHECK (in_thesis IN (0, 1)),
    UNIQUE (muscle_id, movement_id)
);

-- Nowy wiersz „inny" (other) dla własnych ćwiczeń.
CREATE TABLE equipment (
    id INTEGER PRIMARY KEY NOT NULL,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL
);

-- Nowy wiersz „inny" (other) dla własnych ćwiczeń.
CREATE TABLE movement_pattern (
    id INTEGER PRIMARY KEY NOT NULL,
    code TEXT NOT NULL UNIQUE,
    name_pl TEXT NOT NULL
);

CREATE TABLE log_type (
    id INTEGER PRIMARY KEY NOT NULL,
    name_pl TEXT NOT NULL,
    uses_weight INTEGER NOT NULL,
    uses_reps INTEGER NOT NULL,
    uses_time INTEGER NOT NULL,
    uses_distance INTEGER NOT NULL
);

-- Ćwiczenia wbudowane (owner_user_id puste) i własne użytkowników.
-- ZMIANA: klucz obcy właściciela, photo_path, podział numerów.
CREATE TABLE exercise (
    id INTEGER PRIMARY KEY NOT NULL,
    source_id TEXT UNIQUE,
    name_pl TEXT NOT NULL,
    name_en TEXT,
    equipment_id INTEGER NOT NULL REFERENCES equipment(id),
    movement_pattern_id INTEGER NOT NULL REFERENCES movement_pattern(id),
    log_type_id INTEGER NOT NULL REFERENCES log_type(id),
    instruction TEXT,
    tip TEXT,
    owner_user_id INTEGER REFERENCES user(id) ON DELETE CASCADE,
    is_archived INTEGER NOT NULL DEFAULT 0 CHECK (is_archived IN (0, 1)),
    base_exercise_id INTEGER REFERENCES exercise(id) DEFERRABLE INITIALLY DEFERRED,
    is_home INTEGER NOT NULL DEFAULT 0 CHECK (is_home IN (0, 1)),  -- ćwiczenie typowo domowe, ukrywane w słowniku
    photo_path TEXT,                           -- zdjęcie własnego ćwiczenia w pamięci aplikacji
    CHECK ((owner_user_id IS NULL) = (id < 1000000))
);
CREATE INDEX idx_exercise_owner ON exercise(owner_user_id);

CREATE TABLE exercise_muscle (
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    muscle_id INTEGER NOT NULL REFERENCES muscle(id),
    weight REAL NOT NULL CHECK (weight IN (1, 0.5)),
    region_id INTEGER,
    PRIMARY KEY (exercise_id, muscle_id),
    FOREIGN KEY (region_id, muscle_id) REFERENCES muscle_region(id, muscle_id)
);
CREATE INDEX idx_exercise_muscle_muscle ON exercise_muscle(muscle_id);

CREATE TABLE exercise_function (
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    muscle_function_id INTEGER NOT NULL REFERENCES muscle_function(id),
    is_primary INTEGER NOT NULL CHECK (is_primary IN (0, 1)),
    PRIMARY KEY (exercise_id, muscle_function_id)
);
CREATE INDEX idx_exercise_function_function ON exercise_function(muscle_function_id);

CREATE TABLE exercise_image (
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    frame_no INTEGER NOT NULL,
    path TEXT NOT NULL,
    attribution_id INTEGER NOT NULL REFERENCES attribution(id),
    PRIMARY KEY (exercise_id, frame_no)
);

-- ===== 2. UŻYTKOWNIK =====

-- Gość to zawsze wiersz nr 1, więc nie da się utworzyć drugiego.
CREATE TABLE user (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    is_guest INTEGER NOT NULL CHECK (is_guest = (id = 1)),
    username TEXT COLLATE NOCASE,
    password_hash TEXT,                        -- algorytm, liczba iteracji, sól i skrót
    email TEXT COLLATE NOCASE,
    first_name TEXT,
    last_name TEXT,
    gender TEXT,                               -- male / female / puste
    created_at INTEGER NOT NULL,
    birth_date TEXT,                           -- rrrr-mm-dd / puste
    CHECK (is_guest = 1 OR (username IS NOT NULL AND password_hash IS NOT NULL))
);
CREATE UNIQUE INDEX idx_user_username ON user(username);
CREATE UNIQUE INDEX idx_user_email ON user(email);

-- Jeden wiersz: kto jest teraz zalogowany.
CREATE TABLE app_state (
    id INTEGER PRIMARY KEY NOT NULL CHECK (id = 1),
    current_user_id INTEGER REFERENCES user(id) ON DELETE SET NULL,
    is_login_remembered INTEGER NOT NULL CHECK (is_login_remembered IN (0, 1)),
    theme TEXT NOT NULL DEFAULT 'dark' CHECK (theme IN ('dark', 'light', 'system'))
);

CREATE TABLE user_settings (
    user_id INTEGER PRIMARY KEY NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    weekly_goal INTEGER NOT NULL CHECK (weekly_goal BETWEEN 1 AND 7),
    selected_system_id INTEGER REFERENCES training_system(id) ON DELETE SET NULL,
    is_rest_signal_enabled INTEGER NOT NULL CHECK (is_rest_signal_enabled IN (0, 1)),
    is_notifications_enabled INTEGER NOT NULL CHECK (is_notifications_enabled IN (0, 1)),
    is_workout_reminder_enabled INTEGER NOT NULL DEFAULT 0 CHECK (is_workout_reminder_enabled IN (0, 1)),
    workout_reminder_minutes INTEGER NOT NULL DEFAULT 720 CHECK (workout_reminder_minutes BETWEEN 0 AND 1439),   -- od północy
    available_plates TEXT NOT NULL DEFAULT '25,20,15,10,5,2.5,1.25',   -- kg, po przecinku; puste = żaden
    bar_kg INTEGER NOT NULL DEFAULT 20 CHECK (bar_kg IN (0, 10, 15, 20))   -- 0 = gryf się nie liczy
);

CREATE TABLE measurement (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    owner_user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    measured_at INTEGER NOT NULL,
    weight_kg REAL,
    height_cm REAL,
    chest_cm REAL,
    waist_cm REAL, -- pas, na wysokości pępka
    narrow_waist_cm REAL, -- talia, w najwęższym miejscu (wersja 5)
    biceps_cm REAL,
    thigh_cm REAL,
    hips_cm REAL,
    neck_cm REAL, -- od wersji 5 nieużywane, zostaje dla dawnych wartości
    CHECK (COALESCE(weight_kg, height_cm, chest_cm, waist_cm, narrow_waist_cm, biceps_cm, thigh_cm, hips_cm, neck_cm) IS NOT NULL)
);
CREATE INDEX idx_measurement_owner_date ON measurement(owner_user_id, measured_at);

-- Domyślna przerwa ćwiczenia (M6).
CREATE TABLE exercise_preference (
    user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    exercise_id INTEGER NOT NULL REFERENCES exercise(id) ON DELETE CASCADE,
    rest_seconds INTEGER NOT NULL CHECK (rest_seconds > 0),
    PRIMARY KEY (user_id, exercise_id)
);

-- NOWA: lista pod dzwonkiem (F-17). Nowy rodzaj powiadomienia nie wymaga zmiany tabeli.
CREATE TABLE notification (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    owner_user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    type TEXT NOT NULL,
    event_key TEXT NOT NULL,                   -- np. „weekly_goal:3:2026-12-21"; to samo zdarzenie nie powstanie dwa razy
    title TEXT NOT NULL,                       -- nazwa treningu albo liczba; zdanie układa ekran
    body TEXT,                                 -- przy treningu liczba nowych rekordów
    workout_id INTEGER REFERENCES workout(id) ON DELETE CASCADE,
    exercise_id INTEGER REFERENCES exercise(id) ON DELETE CASCADE,
    created_at INTEGER NOT NULL,
    read_at INTEGER                            -- puste = nieprzeczytane
);
CREATE UNIQUE INDEX idx_notification_event ON notification(owner_user_id, event_key);

-- ===== 3. SYSTEMY I PLANY =====

CREATE TABLE training_system (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    owner_user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    name TEXT NOT NULL COLLATE NOCASE,
    description TEXT,
    created_at INTEGER NOT NULL
);
CREATE UNIQUE INDEX idx_training_system_name ON training_system(owner_user_id, name);

CREATE TABLE plan (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    owner_user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    system_id INTEGER REFERENCES training_system(id) ON DELETE CASCADE,   -- puste = „Bez systemu"
    name TEXT NOT NULL,
    position INTEGER NOT NULL
);
CREATE INDEX idx_plan_owner ON plan(owner_user_id);
CREATE INDEX idx_plan_system ON plan(system_id);

-- NOWA: dni tygodnia planu (0, 1 lub kilka). 1 = poniedziałek.
CREATE TABLE plan_day (
    plan_id INTEGER NOT NULL REFERENCES plan(id) ON DELETE CASCADE,
    weekday INTEGER NOT NULL CHECK (weekday BETWEEN 1 AND 7),
    PRIMARY KEY (plan_id, weekday)
);

CREATE TABLE plan_exercise (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    plan_id INTEGER NOT NULL REFERENCES plan(id) ON DELETE CASCADE,
    exercise_id INTEGER NOT NULL REFERENCES exercise(id),
    position INTEGER NOT NULL,
    rest_seconds INTEGER CHECK (rest_seconds > 0),
    note TEXT
);
CREATE INDEX idx_plan_exercise_plan ON plan_exercise(plan_id);
CREATE INDEX idx_plan_exercise_exercise ON plan_exercise(exercise_id);

CREATE TABLE plan_set (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    plan_exercise_id INTEGER NOT NULL REFERENCES plan_exercise(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    reps_min INTEGER,
    reps_max INTEGER,
    rir INTEGER CHECK (rir >= 0),
    duration_seconds INTEGER CHECK (duration_seconds > 0),
    distance_m INTEGER CHECK (distance_m > 0),
    CHECK (reps_min <= reps_max)
);
CREATE INDEX idx_plan_set_exercise ON plan_set(plan_exercise_id);

-- ===== 4. TRENINGI =====

-- Trening jest zapisany, gdy nie ma go w active_session.
CREATE TABLE workout (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    owner_user_id INTEGER NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    plan_id INTEGER REFERENCES plan(id) ON DELETE SET NULL,   -- tylko do „Zapisz zmiany w planie"
    plan_name TEXT,                            -- NOWE: kopia; puste = „Pusty trening"
    system_name TEXT,                          -- kopia
    title TEXT,                                -- wymagany przy zapisie
    note TEXT,
    started_at INTEGER NOT NULL,
    duration_seconds INTEGER NOT NULL CHECK (duration_seconds >= 0)
);
CREATE INDEX idx_workout_owner_date ON workout(owner_user_id, started_at);
CREATE INDEX idx_workout_plan ON workout(plan_id);

CREATE TABLE workout_exercise (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    workout_id INTEGER NOT NULL REFERENCES workout(id) ON DELETE CASCADE,
    exercise_id INTEGER NOT NULL REFERENCES exercise(id),
    plan_exercise_id INTEGER REFERENCES plan_exercise(id) ON DELETE SET NULL,
    -- Liczba serii w planie w chwili startu; NULL = ćwiczenie spoza planu.
    planned_set_count INTEGER CHECK (planned_set_count >= 0),
    position INTEGER NOT NULL,
    rest_seconds INTEGER NOT NULL CHECK (rest_seconds > 0),
    note TEXT,
    is_skipped INTEGER NOT NULL CHECK (is_skipped IN (0, 1))
);
CREATE INDEX idx_workout_exercise_workout ON workout_exercise(workout_id);
CREATE INDEX idx_workout_exercise_exercise ON workout_exercise(exercise_id);
CREATE INDEX idx_workout_exercise_plan ON workout_exercise(plan_exercise_id);

CREATE TABLE workout_set (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    workout_exercise_id INTEGER NOT NULL REFERENCES workout_exercise(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    is_done INTEGER NOT NULL CHECK (is_done IN (0, 1)),
    weight_kg REAL CHECK (weight_kg >= 0),     -- w trybie 5: dodatkowy ciężar
    assist_kg REAL CHECK (assist_kg >= 0),     -- tylko tryb 5
    reps INTEGER CHECK (reps >= 0),
    duration_seconds INTEGER CHECK (duration_seconds >= 0),
    distance_m INTEGER CHECK (distance_m >= 0),
    rir INTEGER CHECK (rir >= 0),
    target_reps_min INTEGER,                   -- target_*: kopia celu z planu
    target_reps_max INTEGER,
    target_rir INTEGER,
    target_duration_seconds INTEGER,
    target_distance_m INTEGER,
    CHECK (weight_kg IS NULL OR assist_kg IS NULL)
);
CREATE INDEX idx_workout_set_exercise ON workout_set(workout_exercise_id);

-- Najwyżej jeden trwający trening na użytkownika.
CREATE TABLE active_session (
    user_id INTEGER PRIMARY KEY NOT NULL REFERENCES user(id) ON DELETE CASCADE,
    workout_id INTEGER NOT NULL REFERENCES workout(id) ON DELETE CASCADE,
    running_since INTEGER,                     -- puste = stoper wstrzymany
    rest_exercise_id INTEGER REFERENCES workout_exercise(id) ON DELETE SET NULL,
    rest_total_seconds INTEGER,                -- puste = nie ma przerwy
    rest_ends_at INTEGER,                      -- gdy przerwa odlicza
    rest_left_seconds INTEGER,                 -- gdy przerwa wstrzymana
    CHECK ((rest_ends_at IS NOT NULL) + (rest_left_seconds IS NOT NULL) = (rest_total_seconds IS NOT NULL))
);
CREATE UNIQUE INDEX idx_active_session_workout ON active_session(workout_id);
CREATE INDEX idx_active_session_rest ON active_session(rest_exercise_id);
