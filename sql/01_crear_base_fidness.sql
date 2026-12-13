-- ============================================================
--  Fidness - Base de datos (MySQL Server)
--  Ejecutar COMPLETO con un usuario administrador (root),
--  en MySQL Workbench: File > Open SQL Script y botón Execute (rayo).
--  Se puede ejecutar varias veces: no borra la información.
-- ============================================================
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS fidness
  CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE fidness;

-- ---------- Tablas ----------
CREATE TABLE IF NOT EXISTS usuarios (
    id              INT AUTO_INCREMENT,
    nombre_usuario  VARCHAR(30)  NOT NULL,
    contrasena      VARCHAR(120) NOT NULL,          -- sal:hash (PBKDF2), nunca texto plano
    nombre_completo VARCHAR(80)  NOT NULL,
    rol             ENUM('ADMIN','CLIENTE') NOT NULL DEFAULT 'CLIENTE',
    CONSTRAINT pk_usuarios PRIMARY KEY (id),
    CONSTRAINT uq_usuarios_nombre UNIQUE (nombre_usuario)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ejercicios (
    id          INT AUTO_INCREMENT,
    nombre      VARCHAR(80)  NOT NULL,
    tipo        ENUM('PIERNA','ESPALDA','BRAZO','PECHO','ABDOMEN') NOT NULL,
    descripcion VARCHAR(500) NOT NULL,
    pasos       TEXT         NOT NULL,
    CONSTRAINT pk_ejercicios PRIMARY KEY (id),
    CONSTRAINT uq_ejercicios_nombre UNIQUE (nombre),
    CONSTRAINT ck_ejercicios_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) > 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS rutinas (
    id         INT AUTO_INCREMENT,
    nombre     VARCHAR(60) NOT NULL,
    usuario_id INT         NOT NULL,
    CONSTRAINT pk_rutinas PRIMARY KEY (id),
    CONSTRAINT fk_rutinas_usuario FOREIGN KEY (usuario_id)
        REFERENCES usuarios (id) ON DELETE CASCADE,
    CONSTRAINT ck_rutinas_nombre CHECK (CHAR_LENGTH(TRIM(nombre)) > 0)
) ENGINE=InnoDB;

-- Tabla intermedia: qué ejercicios tiene cada rutina y en qué orden
CREATE TABLE IF NOT EXISTS rutina_ejercicios (
    rutina_id    INT NOT NULL,
    ejercicio_id INT NOT NULL,
    orden        INT NOT NULL,
    CONSTRAINT pk_rutina_ejercicios PRIMARY KEY (rutina_id, ejercicio_id),
    CONSTRAINT uq_rutina_orden UNIQUE (rutina_id, orden),
    -- Al borrar una rutina se borra su detalle
    CONSTRAINT fk_detalle_rutina FOREIGN KEY (rutina_id)
        REFERENCES rutinas (id) ON DELETE CASCADE,
    -- No se puede borrar un ejercicio que alguna rutina usa
    CONSTRAINT fk_detalle_ejercicio FOREIGN KEY (ejercicio_id)
        REFERENCES ejercicios (id) ON DELETE RESTRICT
) ENGINE=InnoDB;

-- ---------- Usuario de la aplicación (solo lee y modifica datos) ----------
CREATE USER IF NOT EXISTS 'fidness_app'@'localhost' IDENTIFIED BY 'fidness123';
CREATE USER IF NOT EXISTS 'fidness_app'@'127.0.0.1' IDENTIFIED BY 'fidness123';
GRANT SELECT, INSERT, UPDATE, DELETE ON fidness.* TO 'fidness_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON fidness.* TO 'fidness_app'@'127.0.0.1';

-- ---------- Datos iniciales ----------
-- Contraseñas de prueba: admin / admin123   y   cliente1 / cliente123
INSERT IGNORE INTO usuarios (id, nombre_usuario, contrasena, nombre_completo, rol) VALUES
 (1, 'admin', 'VRJ8r8lUpvq2NdkcD8Xo5Q==:BtPJbuoTk8zUiKq19/wh0xECJutvh8TNBl1q0Rzorqc=', 'Ana Rojas', 'ADMIN'),
 (2, 'cliente1', 'x6bT9KFh8hyNH1sJdJUmzA==:RcKeWwogErkmRWsO9QWi/JjqeD0NIyXypf5Hb9GAr7k=', 'Sebastián Salas Chinchilla', 'CLIENTE');

INSERT IGNORE INTO ejercicios (id, nombre, tipo, descripcion, pasos) VALUES
 (1, 'Sentadilla', 'PIERNA', 'Ejercicio para trabajar piernas y glúteos.',
  '1. Párate con los pies a la altura de los hombros.\n2. Baja flexionando las rodillas, con la espalda recta.\n3. Sube empujando con los talones.'),
 (2, 'Zancadas', 'PIERNA', 'Ejercicio para trabajar cuádriceps y glúteos, una pierna a la vez.',
  '1. Párate derecho con los pies juntos.\n2. Da un paso largo hacia adelante y baja hasta que ambas rodillas formen un ángulo de 90 grados.\n3. Empuja con el pie de adelante para volver al inicio y cambia de pierna.'),
 (3, 'Prensa de pierna', 'PIERNA', 'Ejercicio en máquina para trabajar cuádriceps, isquiotibiales y glúteos.',
  '1. Siéntate en la máquina con la espalda apoyada y los pies en la plataforma, separados al ancho de los hombros.\n2. Quita los seguros y baja la plataforma doblando las rodillas despacio.\n3. Empuja la plataforma hasta casi estirar las piernas, sin bloquear las rodillas.'),
 (4, 'Remo con barra', 'ESPALDA', 'Ejercicio para trabajar la espalda.',
  '1. Sujeta la barra con las manos separadas.\n2. Inclina el torso hacia adelante con la espalda recta.\n3. Lleva la barra hacia el abdomen y baja despacio.'),
 (5, 'Curl de bíceps', 'BRAZO', 'Ejercicio para trabajar los bíceps.',
  '1. Toma una mancuerna en cada mano con los brazos estirados.\n2. Dobla los codos y sube las mancuernas hacia los hombros.\n3. Baja despacio hasta estirar los brazos.'),
 (6, 'Press de pecho', 'PECHO', 'Ejercicio para trabajar el pecho, los hombros y los tríceps.',
  '1. Acuéstate en el banco con los pies apoyados en el piso.\n2. Toma la barra con las manos un poco más separadas que los hombros y bájala despacio hasta el pecho.\n3. Empuja la barra hacia arriba hasta estirar los brazos.');
