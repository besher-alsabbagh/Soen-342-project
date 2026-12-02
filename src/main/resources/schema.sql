-- SOEN 342 clinic scheduling - SQLite schema
-- Dates are stored as ISO-8601 text (yyyy-MM-dd, HH:mm, yyyy-MM-ddTHH:mm).

CREATE TABLE IF NOT EXISTS patient (
    patient_id      TEXT PRIMARY KEY,
    first_name      TEXT NOT NULL,
    last_name       TEXT NOT NULL,
    date_of_birth   TEXT,
    phone_number    TEXT
);

CREATE TABLE IF NOT EXISTS administrative_staff (
    staff_id        TEXT PRIMARY KEY,
    name            TEXT
);

CREATE TABLE IF NOT EXISTS health_care_professional (
    professional_id   TEXT PRIMARY KEY,
    name              TEXT,
    license_number    TEXT,
    professional_type TEXT,
    is_external       INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS medical_specialty (
    name            TEXT PRIMARY KEY COLLATE NOCASE
);

-- Association Table Mapping: professional * -- * specialty
CREATE TABLE IF NOT EXISTS professional_specialty (
    professional_id TEXT NOT NULL REFERENCES health_care_professional(professional_id),
    specialty_name  TEXT NOT NULL COLLATE NOCASE REFERENCES medical_specialty(name),
    PRIMARY KEY (professional_id, specialty_name)
);

-- Identity Field (block_id) + Foreign Key Mapping (professional_id)
CREATE TABLE IF NOT EXISTS availability_block (
    block_id           INTEGER PRIMARY KEY AUTOINCREMENT,
    professional_id    TEXT NOT NULL REFERENCES health_care_professional(professional_id),
    day_of_week        TEXT NOT NULL,
    start_time         TEXT NOT NULL,
    end_time           TEXT NOT NULL,
    start_date         TEXT NOT NULL,
    end_date           TEXT NOT NULL,
    repetition_pattern TEXT NOT NULL,
    CHECK (start_time < end_time),
    CHECK (start_date <= end_date)
);

CREATE TABLE IF NOT EXISTS resource (
    resource_id     TEXT PRIMARY KEY,
    name            TEXT NOT NULL,
    type            TEXT
);

CREATE TABLE IF NOT EXISTS referral (
    referral_id               TEXT PRIMARY KEY,
    referral_date             TEXT NOT NULL,
    clinical_reason           TEXT,
    priority                  TEXT NOT NULL,
    status                    TEXT NOT NULL,
    patient_id                TEXT REFERENCES patient(patient_id),
    referring_professional_id TEXT NOT NULL REFERENCES health_care_professional(professional_id),
    requested_specialty       TEXT COLLATE NOCASE REFERENCES medical_specialty(name),
    requested_professional_id TEXT REFERENCES health_care_professional(professional_id),
    CHECK (requested_specialty IS NOT NULL OR requested_professional_id IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS appointment (
    appointment_id   TEXT PRIMARY KEY,
    requested_at     TEXT NOT NULL,
    start_date_time  TEXT NOT NULL,
    end_date_time    TEXT NOT NULL,
    status           TEXT NOT NULL,
    additional_notes TEXT,
    patient_id       TEXT NOT NULL REFERENCES patient(patient_id),
    professional_id  TEXT NOT NULL REFERENCES health_care_professional(professional_id),
    requested_by     TEXT REFERENCES administrative_staff(staff_id),
    referral_id      TEXT REFERENCES referral(referral_id),
    CHECK (start_date_time < end_date_time)
);

-- Association Table Mapping: appointment * -- * resource
CREATE TABLE IF NOT EXISTS resource_allocation (
    appointment_id  TEXT NOT NULL REFERENCES appointment(appointment_id),
    resource_id     TEXT NOT NULL REFERENCES resource(resource_id),
    PRIMARY KEY (appointment_id, resource_id)
);