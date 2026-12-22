CREATE TABLE IF NOT EXISTS personas (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) CHARACTER SET utf8mb4 NOT NULL,
    correo VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_cs NOT NULL,
    CONSTRAINT personas_correo_unique UNIQUE (correo)
);

CREATE TABLE IF NOT EXISTS inscripciones (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    persona_id BIGINT NOT NULL,
    bootcamp_id BIGINT NOT NULL,
    bootcamp_nombre VARCHAR(100) CHARACTER SET utf8mb4 NOT NULL,
    fecha_lanzamiento DATE NOT NULL,
    duracion_dias INT NOT NULL,
    fecha_fin DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    CONSTRAINT inscripciones_persona_bootcamp_unique UNIQUE (persona_id, bootcamp_id),
    CONSTRAINT inscripciones_persona_fk FOREIGN KEY (persona_id) REFERENCES personas (id),
    CONSTRAINT inscripciones_duracion_check CHECK (duracion_dias > 0),
    CONSTRAINT inscripciones_horario_check CHECK (hora_inicio < hora_fin),
    INDEX inscripciones_persona_fin_idx (persona_id, fecha_fin)
);

CREATE TABLE IF NOT EXISTS reportes_pendientes (
    inscripcion_id BIGINT NOT NULL PRIMARY KEY,
    intentos INT NOT NULL DEFAULT 0,
    proximo_intento TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    INDEX reportes_pendientes_intento_idx (proximo_intento)
);
