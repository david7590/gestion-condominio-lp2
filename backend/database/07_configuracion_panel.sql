USE condominios_db;

ALTER TABLE condominio
    ADD COLUMN dia_emision TINYINT NOT NULL DEFAULT 1,
    ADD COLUMN dias_gracia TINYINT NOT NULL DEFAULT 0,
    ADD COLUMN emision_automatica BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT ck_condominio_emision CHECK (dia_emision BETWEEN 1 AND 28),
    ADD CONSTRAINT ck_condominio_gracia CHECK (dias_gracia BETWEEN 0 AND 90);

ALTER TABLE incidencia
    ADD COLUMN id_unidad BIGINT NULL,
    ADD CONSTRAINT fk_incidencia_unidad FOREIGN KEY (id_unidad) REFERENCES unidad(id) ON DELETE SET NULL;

CREATE TABLE plantilla_whatsapp (
    codigo VARCHAR(15) NOT NULL PRIMARY KEY,
    texto VARCHAR(2000) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
