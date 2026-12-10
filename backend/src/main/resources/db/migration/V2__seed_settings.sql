-- V2: default settings (CLAUDE.md section 7). Placeholders until TVTI confirms real values.
-- Read them through SettingsService typed getters; never hard-code these numbers.
INSERT INTO settings (key, value) VALUES
    ('library_capacity',            '50'),
    ('open_time',                   '08:00'),
    ('close_time',                  '17:30'),
    ('loan_days_trainee',           '7'),
    ('loan_days_trainer',           '14'),
    ('loan_days_staff',             '14'),
    ('max_loans_trainee',           '3'),
    ('max_loans_trainer',           '5'),
    ('max_renewals',                '2'),
    ('fines_enabled',               'false'),
    ('fine_per_day_etb',            '2.00'),
    ('zone_mismatch_alert_percent', '20');
