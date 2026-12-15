-- migrate:up
-- Local/demo onboarding accounts. Change these passwords before using real vendor data.
INSERT INTO users (name, email, password_hash, role) VALUES
    ('Demo Canteen', 'canteen@campusgo.local', '$2b$10$XwQuWtXncfosf40km/4vyOZ/Im8aY43/53ky8yjJ28r8Wd0E6Y.g2', 'VENDOR'),
    ('Demo Coffee Shop', 'coffee@campusgo.local', '$2b$10$XwQuWtXncfosf40km/4vyOZ/Im8aY43/53ky8yjJ28r8Wd0E6Y.g2', 'VENDOR');

INSERT INTO vendors (user_id, name, is_open)
SELECT id, 'Main Canteen', TRUE FROM users WHERE email = 'canteen@campusgo.local';

INSERT INTO vendors (user_id, name, is_open)
SELECT id, 'Campus Coffee', TRUE FROM users WHERE email = 'coffee@campusgo.local';

-- migrate:down
DELETE FROM vendors WHERE name IN ('Main Canteen', 'Campus Coffee');
DELETE FROM users WHERE email IN ('canteen@campusgo.local', 'coffee@campusgo.local');
