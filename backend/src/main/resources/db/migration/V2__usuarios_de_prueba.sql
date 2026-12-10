-- =====================================================
-- V2: usuarios de prueba (solo para desarrollo)
-- Las contraseñas están cifradas con BCrypt: aquí solo hay hashes, nunca contraseñas en claro.
-- La tabla de usuarios de prueba con sus contraseñas está en el README.
-- role_id: 1 = ADMIN, 2 = ANALYST, 3 = VIEWER (ver V1).
-- =====================================================

INSERT INTO app_user (username, password_hash, full_name, email, role_id) VALUES
    ('admin1', '$2a$10$0FizWV8CwcYOYpTcRKPzEef3PaRrhPhYhkNamxdHvHI55AoEwONle', 'Administrador de prueba', 'admin1@vulnfollowup.local', 1),
    ('analyst1', '$2a$10$0ChQAEn1HDmLCbZjwOohb.PSb5VLcAM8xmWRs7z/9xHNbqXf7htzG', 'Analista de prueba', 'analyst1@vulnfollowup.local', 2),
    ('viewer1', '$2a$10$yj/57SO0tzWworhC2duvEuZyVT3.zvnF.KktFhAmudqwRPBDzwgmm', 'Lector de prueba', 'viewer1@vulnfollowup.local', 3);
