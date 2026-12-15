-- Example data for local development only (profile "dev"). It is a repeatable migration: Flyway
-- runs it after all versioned ones, and again whenever this file changes, so it is idempotent.
INSERT INTO catalog.services (id, name, duration_minutes, price, active, version, created_at, updated_at) VALUES
    ('00000000-0000-4000-8000-000000000001', 'Corte',            30, 15.00, true,  0, TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('00000000-0000-4000-8000-000000000002', 'Corte y barba',    45, 22.50, true,  0, TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('00000000-0000-4000-8000-000000000003', 'Arreglo de barba', 15, NULL,  true,  0, TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00'),
    ('00000000-0000-4000-8000-000000000004', 'Tinte',            60, 30.00, false, 0, TIMESTAMPTZ '2026-01-01 00:00:00+00', TIMESTAMPTZ '2026-01-01 00:00:00+00')
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    duration_minutes = EXCLUDED.duration_minutes,
    price = EXCLUDED.price,
    active = EXCLUDED.active;
