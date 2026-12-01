-- MySQL 8. Ejecutar después de 11_evaluacion_academica.sql.
USE condominios_db;

DROP PROCEDURE IF EXISTS migrar_responsable_pago_vigente;
DELIMITER $$
CREATE PROCEDURE migrar_responsable_pago_vigente()
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'unidad_persona'
          AND INDEX_NAME = 'uk_unidad_responsable_vigente' AND NON_UNIQUE = 0
    ) THEN
        IF EXISTS (
            SELECT id_unidad FROM unidad_persona
            WHERE responsable_pago = b'1' AND fecha_fin IS NULL
            GROUP BY id_unidad HAVING COUNT(*) > 1
        ) THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Hay responsables vigentes duplicados. Revise las asignaciones antes de migrar.';
        END IF;
        ALTER TABLE unidad_persona
            ADD COLUMN unidad_responsable_vigente BIGINT GENERATED ALWAYS AS (
                CASE WHEN responsable_pago = b'1' AND fecha_fin IS NULL THEN id_unidad END
            ) VIRTUAL,
            ADD UNIQUE KEY uk_unidad_responsable_vigente (unidad_responsable_vigente);
    END IF;
END$$
DELIMITER ;
CALL migrar_responsable_pago_vigente();
DROP PROCEDURE migrar_responsable_pago_vigente;
