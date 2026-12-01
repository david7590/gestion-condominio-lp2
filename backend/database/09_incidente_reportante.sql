USE condominios_db;

-- Las incidencias existentes conservan su visibilidad para la administración.
ALTER TABLE incidencia
    ADD COLUMN id_reportante BIGINT NULL,
    ADD CONSTRAINT fk_incidencia_reportante FOREIGN KEY (id_reportante) REFERENCES persona(id) ON DELETE SET NULL;
