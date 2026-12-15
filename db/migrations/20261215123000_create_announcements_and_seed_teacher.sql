-- migrate:up
CREATE TABLE announcements (
    id         BIGSERIAL PRIMARY KEY,
    teacher_id BIGINT      NOT NULL REFERENCES users(id),
    title      TEXT        NOT NULL,
    body       TEXT        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_announcements_created_at ON announcements (created_at DESC);

-- Demo-only teacher account. Replace/reset this shared demo password before deployment.
INSERT INTO users (name, email, password_hash, role)
VALUES ('Demo Teacher', 'teacher@campusgo.local', '$2b$10$XwQuWtXncfosf40km/4vyOZ/Im8aY43/53ky8yjJ28r8Wd0E6Y.g2', 'TEACHER');

-- migrate:down
DELETE FROM announcements WHERE teacher_id IN (SELECT id FROM users WHERE email = 'teacher@campusgo.local');
DELETE FROM users WHERE email = 'teacher@campusgo.local';
DROP TABLE IF EXISTS announcements;
