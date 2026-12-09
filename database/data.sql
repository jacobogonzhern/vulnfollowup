-- =====================================================
-- data.sql: datos de prueba de VulnFollowUp (solo desarrollo)
-- Ejecutar DESPUÉS de schema.sql sobre una base de datos vacía:
--   psql -U <usuario> -d <base> -f database/schema.sql -f database/data.sql
-- Con la aplicación en marcha NO hace falta: Flyway crea el esquema y los usuarios (V1, V2) y los mismos
-- datos se cargan desde data/*.json con APP_SEED=true. Este fichero es la versión SQL de esos JSON.
-- Los roles ya los inserta schema.sql. Contraseñas: solo hashes BCrypt (las de prueba están en el README).
-- =====================================================

-- Usuarios de prueba (role_id: 1 = ADMIN, 2 = ANALYST, 3 = VIEWER)
INSERT INTO app_user (username, password_hash, full_name, email, role_id) VALUES
    ('admin1', '$2a$10$0FizWV8CwcYOYpTcRKPzEef3PaRrhPhYhkNamxdHvHI55AoEwONle', 'Administrador de prueba', 'admin1@vulnfollowup.local', 1),
    ('analyst1', '$2a$10$0ChQAEn1HDmLCbZjwOohb.PSb5VLcAM8xmWRs7z/9xHNbqXf7htzG', 'Analista de prueba', 'analyst1@vulnfollowup.local', 2),
    ('viewer1', '$2a$10$yj/57SO0tzWworhC2duvEuZyVT3.zvnF.KktFhAmudqwRPBDzwgmm', 'Lector de prueba', 'viewer1@vulnfollowup.local', 3);

-- Proveedores TIC (data/proveedores.json)
INSERT INTO ict_provider (name, service, criticality, contract_ref, contract_end, next_review_date, contact_name, contact_email)
VALUES ('Cloud Iberia S.A.', 'Alojamiento en la nube de los servidores de producción', 'ALTA', 'CI-2025-014', '2028-06-30', '2027-01-15', 'Marta Salas', 'soporte@cloudiberia.example');
INSERT INTO ict_provider (name, service, criticality, contract_ref, contract_end, next_review_date, contact_name, contact_email)
VALUES ('SecureMail Europe', 'Servicio de correo electrónico corporativo', 'MEDIA', 'SM-2024-203', '2027-12-31', '2027-03-01', 'Pablo Ruiz', 'cuentas@securemail.example');
INSERT INTO ict_provider (name, service, criticality, contract_ref, contract_end, next_review_date, contact_name, contact_email)
VALUES ('NetLink Telecom', 'Conectividad y acceso remoto (VPN)', 'ALTA', 'NL-2025-077', '2028-03-31', '2027-02-10', 'Elena Mora', 'nocs@netlink.example');
INSERT INTO ict_provider (name, service, criticality, contract_ref, contract_end, next_review_date, contact_name, contact_email)
VALUES ('DataVault Backup', 'Copias de seguridad externas', 'BAJA', 'DV-2023-310', NULL, '2026-06-30', 'Raúl Vega', 'ayuda@datavault.example');

-- Activos (data/activos.json)
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('API de pagos', 'API', 'Equipo de Pagos', 'PROD', TRUE, (SELECT id FROM ict_provider WHERE name = 'Cloud Iberia S.A.'));
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('Portal web de clientes', 'APLICACION_WEB', 'Equipo Web', 'PROD', TRUE, (SELECT id FROM ict_provider WHERE name = 'Cloud Iberia S.A.'));
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('Servidor de base de datos principal', 'BASE_DATOS', 'Equipo de Datos', 'PROD', FALSE, (SELECT id FROM ict_provider WHERE name = 'Cloud Iberia S.A.'));
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('Servidor de correo', 'SERVIDOR', 'Sistemas', 'PROD', TRUE, (SELECT id FROM ict_provider WHERE name = 'SecureMail Europe'));
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('VPN corporativa', 'SERVIDOR', 'Redes', 'PROD', TRUE, (SELECT id FROM ict_provider WHERE name = 'NetLink Telecom'));
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('Aplicación de banca móvil', 'APLICACION_WEB', 'Equipo Móvil', 'PRE', TRUE, NULL);
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('Servidor de ficheros', 'SERVIDOR', 'Sistemas', 'PROD', FALSE, (SELECT id FROM ict_provider WHERE name = 'DataVault Backup'));
INSERT INTO asset (name, type, owner, environment, internet_exposed, provider_id)
VALUES ('Panel de administración', 'APLICACION_WEB', 'Equipo Web', 'DEV', FALSE, NULL);

-- Vulnerabilidades con su valoración CVSS vigente, activos afectados y referencias (data/vulnerabilidades-ok.json)
-- Todas las crea y valora admin1.
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0001', 'Inyección SQL en el buscador de transferencias', 'Inyección SQL en el buscador de transferencias. Detectada en la revisión de seguridad de 2026-10-01.', '2026-10-01', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0001'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H', 9.8, 'CRITICA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0001'), (SELECT id FROM asset WHERE name = 'API de pagos'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0001'), 'https://nvd.nist.gov/vuln/detail/VFU-0001');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0002', 'Ejecución remota de código en el servidor de aplicaciones', 'Ejecución remota de código en el servidor de aplicaciones. Detectada en la revisión de seguridad de 2026-10-02.', '2026-10-02', 'PENDIENTE_REMEDIACION', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0002'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:C/C:H/I:H/A:H', 10, 'CRITICA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0002'), (SELECT id FROM asset WHERE name = 'Portal web de clientes'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0002'), (SELECT id FROM asset WHERE name = 'Panel de administración'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0002'), 'https://nvd.nist.gov/vuln/detail/VFU-0002');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0003', 'Cross-site scripting reflejado en el formulario de contacto', 'Cross-site scripting reflejado en el formulario de contacto. Detectada en la revisión de seguridad de 2026-10-03.', '2026-10-03', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0003'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:C/C:L/I:L/A:N', 6.1, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0003'), (SELECT id FROM asset WHERE name = 'Portal web de clientes'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0003'), 'https://nvd.nist.gov/vuln/detail/VFU-0003');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0004', 'Escalada de privilegios en el panel de administración', 'Escalada de privilegios en el panel de administración. Detectada en la revisión de seguridad de 2026-10-04.', '2026-10-04', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0004'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H', 8.8, 'ALTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0004'), (SELECT id FROM asset WHERE name = 'Panel de administración'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0004'), 'https://nvd.nist.gov/vuln/detail/VFU-0004');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0005', 'Exposición de datos sensibles en respuestas de error', 'Exposición de datos sensibles en respuestas de error. Detectada en la revisión de seguridad de 2026-10-05.', '2026-10-05', 'RESUELTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0005'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:N/A:N', 7.5, 'ALTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0005'), (SELECT id FROM asset WHERE name = 'API de pagos'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0005'), 'https://nvd.nist.gov/vuln/detail/VFU-0005');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0006', 'Denegación de servicio por petición malformada', 'Denegación de servicio por petición malformada. Detectada en la revisión de seguridad de 2026-10-06.', '2026-10-06', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0006'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:N/I:N/A:H', 7.5, 'ALTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0006'), (SELECT id FROM asset WHERE name = 'API de pagos'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0006'), (SELECT id FROM asset WHERE name = 'Portal web de clientes'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0006'), 'https://nvd.nist.gov/vuln/detail/VFU-0006');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0007', 'Elevación de privilegios local en el servidor de ficheros', 'Elevación de privilegios local en el servidor de ficheros. Detectada en la revisión de seguridad de 2026-10-07.', '2026-10-07', 'PENDIENTE_REMEDIACION', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0007'), '3.1', 'CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:H/I:H/A:H', 7.8, 'ALTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0007'), (SELECT id FROM asset WHERE name = 'Servidor de ficheros'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0007'), 'https://nvd.nist.gov/vuln/detail/VFU-0007');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0008', 'Ataque de intermediario por cifrado débil en la VPN', 'Ataque de intermediario por cifrado débil en la VPN. Detectada en la revisión de seguridad de 2026-10-08.', '2026-10-08', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0008'), '3.1', 'CVSS:3.1/AV:N/AC:H/PR:N/UI:N/S:U/C:H/I:H/A:H', 8.1, 'ALTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0008'), (SELECT id FROM asset WHERE name = 'VPN corporativa'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0008'), 'https://nvd.nist.gov/vuln/detail/VFU-0008');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0009', 'Divulgación de información en la cabecera del servidor', 'Divulgación de información en la cabecera del servidor. Detectada en la revisión de seguridad de 2026-10-09.', '2026-10-09', 'CERRADA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0009'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N', 5.3, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0009'), (SELECT id FROM asset WHERE name = 'Portal web de clientes'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0009'), 'https://nvd.nist.gov/vuln/detail/VFU-0009');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0010', 'Falta de límite de intentos en el inicio de sesión', 'Falta de límite de intentos en el inicio de sesión. Detectada en la revisión de seguridad de 2026-10-10.', '2026-10-10', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0010'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N', 5.3, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0010'), (SELECT id FROM asset WHERE name = 'Aplicación de banca móvil'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0010'), 'https://nvd.nist.gov/vuln/detail/VFU-0010');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0011', 'Lectura de ficheros arbitrarios mediante ruta relativa', 'Lectura de ficheros arbitrarios mediante ruta relativa. Detectada en la revisión de seguridad de 2026-10-11.', '2026-10-11', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0011'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:H/I:N/A:N', 6.5, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0011'), (SELECT id FROM asset WHERE name = 'Servidor de ficheros'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0011'), 'https://nvd.nist.gov/vuln/detail/VFU-0011');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0012', 'Contraseña por defecto en la base de datos de pruebas', 'Contraseña por defecto en la base de datos de pruebas. Detectada en la revisión de seguridad de 2026-10-12.', '2026-10-12', 'PENDIENTE_REMEDIACION', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0012'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H', 9.8, 'CRITICA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0012'), (SELECT id FROM asset WHERE name = 'Servidor de base de datos principal'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0012'), 'https://nvd.nist.gov/vuln/detail/VFU-0012');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0013', 'Suplantación de remitente por falta de SPF y DKIM', 'Suplantación de remitente por falta de SPF y DKIM. Detectada en la revisión de seguridad de 2026-10-13.', '2026-10-13', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0013'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:L/I:L/A:N', 5.4, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0013'), (SELECT id FROM asset WHERE name = 'Servidor de correo'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0013'), 'https://nvd.nist.gov/vuln/detail/VFU-0013');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0014', 'Almacenamiento inseguro de tokens en la aplicación móvil', 'Almacenamiento inseguro de tokens en la aplicación móvil. Detectada en la revisión de seguridad de 2026-10-14.', '2026-10-14', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0014'), '3.1', 'CVSS:3.1/AV:P/AC:L/PR:N/UI:N/S:U/C:L/I:N/A:N', 2.4, 'BAJA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0014'), (SELECT id FROM asset WHERE name = 'Aplicación de banca móvil'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0014'), 'https://nvd.nist.gov/vuln/detail/VFU-0014');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0015', 'Registro de contraseñas en los logs de depuración', 'Registro de contraseñas en los logs de depuración. Detectada en la revisión de seguridad de 2026-10-15.', '2026-10-15', 'RESUELTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0015'), '3.1', 'CVSS:3.1/AV:L/AC:L/PR:L/UI:N/S:U/C:L/I:N/A:N', 3.3, 'BAJA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0015'), (SELECT id FROM asset WHERE name = 'Panel de administración'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0015'), 'https://nvd.nist.gov/vuln/detail/VFU-0015');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0016', 'Fallo de control de acceso en la descarga de informes', 'Fallo de control de acceso en la descarga de informes. Detectada en la revisión de seguridad de 2026-10-16.', '2026-10-16', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0016'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:L/UI:N/S:U/C:L/I:N/A:N', 4.3, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0016'), (SELECT id FROM asset WHERE name = 'Portal web de clientes'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0016'), (SELECT id FROM asset WHERE name = 'Servidor de ficheros'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0016'), 'https://nvd.nist.gov/vuln/detail/VFU-0016');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0017', 'Biblioteca de terceros con vulnerabilidad conocida de deserialización', 'Biblioteca de terceros con vulnerabilidad conocida de deserialización. Detectada en la revisión de seguridad de 2026-10-17.', '2026-10-17', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0017'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H', 9.8, 'CRITICA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0017'), (SELECT id FROM asset WHERE name = 'API de pagos'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0017'), 'https://nvd.nist.gov/vuln/detail/VFU-0017');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0018', 'Certificado TLS caducado en el servidor de correo', 'Certificado TLS caducado en el servidor de correo. Detectada en la revisión de seguridad de 2026-10-18.', '2026-10-18', 'RESUELTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0018'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:L/I:L/A:N', 4.3, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0018'), (SELECT id FROM asset WHERE name = 'Servidor de correo'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0018'), 'https://nvd.nist.gov/vuln/detail/VFU-0018');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0019', 'Suplantación de petición en sitios cruzados (CSRF) en el panel', 'Suplantación de petición en sitios cruzados (CSRF) en el panel. Detectada en la revisión de seguridad de 2026-10-19.', '2026-10-19', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0019'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:R/S:U/C:N/I:H/A:N', 6.5, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0019'), (SELECT id FROM asset WHERE name = 'Panel de administración'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0019'), 'https://nvd.nist.gov/vuln/detail/VFU-0019');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0020', 'Inyección de comandos en el módulo de copias de seguridad', 'Inyección de comandos en el módulo de copias de seguridad. Detectada en la revisión de seguridad de 2026-10-20.', '2026-10-20', 'PENDIENTE_REMEDIACION', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0020'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:H/UI:N/S:U/C:H/I:H/A:H', 7.2, 'ALTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0020'), (SELECT id FROM asset WHERE name = 'Servidor de base de datos principal'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0020'), (SELECT id FROM asset WHERE name = 'Servidor de ficheros'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0020'), 'https://nvd.nist.gov/vuln/detail/VFU-0020');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0021', 'Puerto de administración de la base de datos expuesto a Internet', 'Puerto de administración de la base de datos expuesto a Internet. Detectada en la revisión de seguridad de 2026-10-21.', '2026-10-21', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0021'), '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:N', 9.1, 'CRITICA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0021'), (SELECT id FROM asset WHERE name = 'Servidor de base de datos principal'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0021'), 'https://nvd.nist.gov/vuln/detail/VFU-0021');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0022', 'Falta de cifrado en reposo de las copias de seguridad', 'Falta de cifrado en reposo de las copias de seguridad. Detectada en la revisión de seguridad de 2026-10-22.', '2026-10-22', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0022'), '3.1', 'CVSS:3.1/AV:P/AC:L/PR:N/UI:N/S:U/C:H/I:N/A:N', 4.6, 'MEDIA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0022'), (SELECT id FROM asset WHERE name = 'Servidor de ficheros'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0022'), 'https://nvd.nist.gov/vuln/detail/VFU-0022');
INSERT INTO vulnerability (identifier, title, description, published_date, status, created_by)
VALUES ('VFU-0023', 'Cadena de dependencias comprometida en el proceso de compilación', 'Paquete malicioso detectado en el pipeline de integración continua.', '2026-10-23', 'ABIERTA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO cvss_assessment (vulnerability_id, cvss_version, vector, base_score, severity, assessed_by)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0023'), '4.0', 'CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:H/SC:N/SI:N/SA:N', 9.3, 'CRITICA', (SELECT id FROM app_user WHERE username = 'admin1'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0023'), (SELECT id FROM asset WHERE name = 'API de pagos'));
INSERT INTO vulnerability_asset (vulnerability_id, asset_id)
VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0023'), (SELECT id FROM asset WHERE name = 'Portal web de clientes'));
INSERT INTO vulnerability_reference (vulnerability_id, url) VALUES ((SELECT id FROM vulnerability WHERE identifier = 'VFU-0023'), 'https://example.com/aviso-cadena-suministro');
