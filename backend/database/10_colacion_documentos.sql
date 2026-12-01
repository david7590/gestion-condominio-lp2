USE condominios_db;

-- Normaliza las comparaciones del catálogo entre instalaciones con colaciones distintas.
-- La sincronización de correo entre persona y usuario conserva su propio disparador.
DELIMITER $$
DROP TRIGGER IF EXISTS persona_documento_insert $$
CREATE TRIGGER persona_documento_insert BEFORE INSERT ON persona FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM tipo_documento t
                   WHERE CAST(t.codigo AS BINARY) = CAST(NEW.tipo_documento AS BINARY)
                     AND t.estado = 1
                     AND REGEXP_LIKE(CONVERT(NEW.nro_documento USING utf8mb4) COLLATE utf8mb4_0900_ai_ci,
                                     CONVERT(t.patron USING utf8mb4) COLLATE utf8mb4_0900_ai_ci, 'c')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El documento no cumple el formato de su tipo';
    END IF;
END $$
DROP TRIGGER IF EXISTS persona_documento_update $$
CREATE TRIGGER persona_documento_update BEFORE UPDATE ON persona FOR EACH ROW
BEGIN
    IF (NOT (NEW.tipo_documento <=> OLD.tipo_documento) OR NOT (NEW.nro_documento <=> OLD.nro_documento))
       AND NOT EXISTS (SELECT 1 FROM tipo_documento t
                       WHERE CAST(t.codigo AS BINARY) = CAST(NEW.tipo_documento AS BINARY)
                         AND t.estado = 1
                         AND REGEXP_LIKE(CONVERT(NEW.nro_documento USING utf8mb4) COLLATE utf8mb4_0900_ai_ci,
                                         CONVERT(t.patron USING utf8mb4) COLLATE utf8mb4_0900_ai_ci, 'c')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El documento no cumple el formato de su tipo';
    END IF;
END $$
DELIMITER ;
