-- MySQL 8. Aplica esta actualización al esquema operativo con 01–10 ya instalados.
USE condominios_db;

DROP PROCEDURE IF EXISTS migrar_evaluacion_academica;
DELIMITER $$
CREATE PROCEDURE migrar_evaluacion_academica()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'unidad' AND COLUMN_NAME = 'mora') THEN
        ALTER TABLE unidad ADD COLUMN mora BOOLEAN NOT NULL DEFAULT FALSE;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recibo' AND COLUMN_NAME = 'fecha_pago') THEN
        ALTER TABLE recibo ADD COLUMN fecha_pago DATE NULL;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
               WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'recibo'
                 AND CONSTRAINT_NAME = 'ck_recibo_estado') THEN
        ALTER TABLE recibo DROP CHECK ck_recibo_estado;
    END IF;
    ALTER TABLE recibo ADD CONSTRAINT ck_recibo_estado CHECK (estado BETWEEN 1 AND 5);
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'usuario' AND COLUMN_NAME = 'nombre') THEN
        ALTER TABLE usuario ADD COLUMN nombre VARCHAR(160) NOT NULL DEFAULT 'Administrador';
    END IF;
END$$
DELIMITER ;
CALL migrar_evaluacion_academica();
DROP PROCEDURE migrar_evaluacion_academica;

START TRANSACTION;
UPDATE usuario u JOIN persona p ON p.id = u.id_persona
SET u.nombre = CONCAT_WS(' ', p.nombres, p.apellidos)
WHERE u.nombre = 'Administrador';

UPDATE recibo r JOIN (
    SELECT id_recibo, DATE(MAX(fecha_pago)) AS fecha
    FROM pago WHERE estado = 2 GROUP BY id_recibo
) p ON p.id_recibo = r.id SET r.fecha_pago = p.fecha WHERE r.estado = 3 AND r.fecha_pago IS NULL;

INSERT INTO rol (codigo, nombre, descripcion)
SELECT 'RESIDENTE', 'Residente', 'Consulta sus unidades y recibos y registra comprobantes propios'
WHERE NOT EXISTS (SELECT 1 FROM rol WHERE codigo = 'RESIDENTE');

UPDATE unidad u SET mora = EXISTS (
    SELECT 1 FROM recibo r JOIN periodo p ON p.id = r.id_periodo
    WHERE r.id_unidad = u.id AND r.estado IN (1,2,4)
      AND p.anio * 12 + p.mes < YEAR(CURRENT_DATE) * 12 + MONTH(CURRENT_DATE)
);
COMMIT;
