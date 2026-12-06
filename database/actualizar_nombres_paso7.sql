-- =====================================================================
-- Paso 7 · Nombres de prueba hondureños (para una base que ya está cargada)
-- Ejecutar UNA vez en DBeaver o con:
--   Get-Content database\actualizar_nombres_paso7.sql -Encoding UTF8 | docker exec -i <contenedor> mysql -uroot -p<clave> hotel_vista_mar
-- Si prefiere empezar de cero, vuelva a cargar hotel_vista_mar.sql (ya trae estos nombres).
-- =====================================================================
SET NAMES utf8mb4;
USE hotel_vista_mar;

UPDATE usuario SET nombre_completo = 'Óscar Ramón Matute Aguilar'   WHERE username = 'gerente';
UPDATE usuario SET nombre_completo = 'Dunia Marisol Cálix Bonilla'  WHERE username = 'recepcion1';
UPDATE usuario SET nombre_completo = 'Wilmer Josué Andino Funes'    WHERE username = 'recepcion2';
UPDATE usuario SET nombre_completo = 'Santos Reinaldo Euceda Lagos' WHERE username = 'mantenimiento1';

-- segundo empleado de mantenimiento (contraseña Mant2026*), solo si no existe
INSERT INTO usuario (id_rol, username, password_hash, nombre_completo, correo)
SELECT r.id_rol, 'mantenimiento2', '$2b$10$WhKYaEGZo4ZZYlpHf7mT5u9F9bHT37gFTSaGoMX4uZCkRdDVZYSLu', 'Iris Yolany Padilla Turcios', NULL
  FROM rol r
 WHERE r.nombre = 'Mantenimiento' AND NOT EXISTS (SELECT 1 FROM usuario WHERE username = 'mantenimiento2');

UPDATE cliente SET nombre = 'Glenda Carolina',  apellido = 'Maradiaga Zúniga', correo = 'glenda.maradiaga@gmail.com'  WHERE numero_documento = '0601-1990-01234';
UPDATE cliente SET nombre = 'Nelson Armando',   apellido = 'Godoy Velásquez'                                         WHERE numero_documento = '0801-1985-04567';
UPDATE cliente SET nombre = 'Roxana Elizabeth', apellido = 'Portillo Guevara', correo = 'roxana.portillo@outlook.com' WHERE numero_documento = 'A01234567';
UPDATE cliente SET nombre = 'Elvin Alexander',  apellido = 'Ramos Sevilla'                                           WHERE numero_documento = '0615-1998-00321';
UPDATE cliente SET nombre = 'Yessenia Lizeth',  apellido = 'Ordóñez Bustillo', correo = 'yessenia.ordonez@yahoo.com'  WHERE numero_documento = '0601-1995-07788';

SELECT username, nombre_completo FROM usuario ORDER BY id_usuario;
SELECT numero_documento, nombre, apellido FROM cliente ORDER BY id_cliente;
