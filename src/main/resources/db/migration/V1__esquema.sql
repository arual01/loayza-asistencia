-- =====================================================================
-- CAPA DE BASE DE DATOS — Esquema
-- La base de datos es el almacén; el Excel es sólo un formato de salida.
-- =====================================================================

CREATE TABLE sede (
    id          SERIAL PRIMARY KEY,
    nombre      VARCHAR(80)  NOT NULL UNIQUE,
    direccion   VARCHAR(200) NOT NULL DEFAULT '',
    latitud     DOUBLE PRECISION,
    longitud    DOUBLE PRECISION,
    radio_m     INTEGER      NOT NULL DEFAULT 200,   -- geocerca configurable POR SEDE
    activa      BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE trabajadora (
    id          SERIAL PRIMARY KEY,
    nombres     VARCHAR(80)  NOT NULL,
    apellidos   VARCHAR(80)  NOT NULL DEFAULT '',
    rol         VARCHAR(20)  NOT NULL DEFAULT 'PODOLOGA'  CHECK (rol IN ('PODOLOGA','CAJERA')),
    sede_id     INTEGER      REFERENCES sede(id),
    estado      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVA'    CHECK (estado IN ('ACTIVA','POR_VALIDAR','BAJA')),
    creada_en   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE dispositivo (
    id            SERIAL PRIMARY KEY,
    clave_publica TEXT        NOT NULL,          -- llave pública ECDSA P-256 (SPKI, base64)
    etiqueta      VARCHAR(80) NOT NULL DEFAULT '',
    activado_en   TIMESTAMPTZ NOT NULL DEFAULT now(),
    ultimo_uso    TIMESTAMPTZ,
    revocado      BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE TABLE codigo_activacion (
    codigo     VARCHAR(12) PRIMARY KEY,
    etiqueta   VARCHAR(80) NOT NULL DEFAULT '',
    expira_en  TIMESTAMPTZ NOT NULL,
    usado      BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE TABLE token_captura (
    token      UUID PRIMARY KEY,
    emitido_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    usado      BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE TABLE foto (
    id         BIGSERIAL PRIMARY KEY,
    contenido  BYTEA       NOT NULL,
    tipo_mime  VARCHAR(40) NOT NULL DEFAULT 'image/jpeg',
    bytes      INTEGER     NOT NULL,
    subida_en  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE marcacion (
    id               BIGSERIAL PRIMARY KEY,
    trabajadora_id   INTEGER     NOT NULL REFERENCES trabajadora(id),
    sede_id          INTEGER     NOT NULL REFERENCES sede(id),
    tipo             VARCHAR(10) NOT NULL CHECK (tipo IN ('ENTRADA','SALIDA')),
    hora_servidor    TIMESTAMPTZ NOT NULL,       -- la ÚNICA hora con autoridad
    fecha            DATE        NOT NULL,       -- día en America/Lima
    hora_dispositivo TIMESTAMPTZ,                -- informativa
    latitud          DOUBLE PRECISION,
    longitud         DOUBLE PRECISION,
    precision_m      DOUBLE PRECISION,
    dispositivo_id   INTEGER     REFERENCES dispositivo(id),
    foto_id          BIGINT      REFERENCES foto(id),
    nota             VARCHAR(300) NOT NULL DEFAULT '',
    estado           VARCHAR(20) NOT NULL CHECK (estado IN ('REGISTRADA','EN_REVISION','APROBADA','RECHAZADA')),
    origen           VARCHAR(10) NOT NULL DEFAULT 'APP' CHECK (origen IN ('APP','MANUAL')),
    intervenida      BOOLEAN     NOT NULL DEFAULT FALSE,
    creada_en        TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_marcacion_fecha ON marcacion (fecha, sede_id);
CREATE INDEX ix_marcacion_trab  ON marcacion (trabajadora_id, fecha);
CREATE INDEX ix_marcacion_estado ON marcacion (estado);

-- Evidencia: el resultado de CADA verificación antifraude (principio 4)
CREATE TABLE verificacion_resultado (
    id            BIGSERIAL PRIMARY KEY,
    marcacion_id  BIGINT      NOT NULL REFERENCES marcacion(id),
    nombre        VARCHAR(60) NOT NULL,
    resultado     VARCHAR(10) NOT NULL CHECK (resultado IN ('OK','DUDA','FALLA')),
    detalle       VARCHAR(300) NOT NULL DEFAULT ''
);
CREATE INDEX ix_verif_marcacion ON verificacion_resultado (marcacion_id);

-- Patrón Command: cada intervención de la administradora queda registrada
-- con su Memento (estado previo) para poder deshacerla.
CREATE TABLE accion_admin (
    id            BIGSERIAL PRIMARY KEY,
    tipo          VARCHAR(30)  NOT NULL,
    marcacion_id  BIGINT       NOT NULL REFERENCES marcacion(id),
    administradora VARCHAR(60) NOT NULL,
    realizada_en  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    descripcion   VARCHAR(300) NOT NULL,
    recuerdo      TEXT,                          -- Memento serializado
    deshecha      BOOLEAN      NOT NULL DEFAULT FALSE
);

-- Patrón Proxy: cada acceso a una foto queda registrado
CREATE TABLE acceso_foto (
    id             BIGSERIAL PRIMARY KEY,
    foto_id        BIGINT      NOT NULL,
    administradora VARCHAR(60) NOT NULL,
    accedido_en    TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Intentos rechazados (p. ej. la séptima marcación del día): nada se descarta en silencio
CREATE TABLE intento_rechazado (
    id             BIGSERIAL PRIMARY KEY,
    trabajadora_id INTEGER,
    sede_id        INTEGER,
    motivo         VARCHAR(200) NOT NULL,
    ocurrido_en    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
