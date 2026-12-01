-- Ejecutar en MySQL Workbench sobre condominios_db con el backend detenido.
-- Para una instalación anterior con el esquema condominio_db, primero copia
-- la base al nuevo nombre (incluyendo vistas y triggers) y aplica 04 si corresponde.
-- MySQL confirma el DDL por separado. Guarda un respaldo antes de ejecutar.
USE condominios_db;
SET @modo_actualizaciones = @@SESSION.sql_safe_updates;
SET SESSION sql_safe_updates = 0;

DROP PROCEDURE IF EXISTS migrar_estado;
DELIMITER //
CREATE PROCEDURE migrar_estado(IN tabla VARCHAR(32), IN regla VARCHAR(64),
                               IN etiquetas VARCHAR(200), IN defecto INT)
BEGIN
    DECLARE tipo VARCHAR(32);
    SELECT DATA_TYPE INTO tipo FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tabla AND COLUMN_NAME = 'estado';
    IF tipo IN ('varchar', 'char', 'enum') THEN
        IF EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
                   WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = tabla AND CONSTRAINT_NAME = regla) THEN
            SET @ddl = CONCAT('ALTER TABLE `', tabla, '` DROP CHECK `', regla, '`');
            PREPARE sentencia FROM @ddl;
            EXECUTE sentencia;
            DEALLOCATE PREPARE sentencia;
        END IF;
        -- FIELD conserva el orden explícito de los códigos. Conserva también
        -- valores ya convertidos si se reanuda tras una interrupción.
        SET @ddl = CONCAT('UPDATE `', tabla, '` SET estado = FIELD(estado, ', etiquetas,
                          ') WHERE FIELD(estado, ', etiquetas, ') > 0');
        PREPARE sentencia FROM @ddl;
        EXECUTE sentencia;
        DEALLOCATE PREPARE sentencia;
        SET @ddl = CONCAT('ALTER TABLE `', tabla, '` MODIFY estado TINYINT NOT NULL DEFAULT ', defecto,
                          ', ADD CONSTRAINT `', regla, '` CHECK (estado BETWEEN 1 AND ',
                          1 + CHAR_LENGTH(etiquetas) - CHAR_LENGTH(REPLACE(etiquetas, ',', '')), ')');
        PREPARE sentencia FROM @ddl;
        EXECUTE sentencia;
        DEALLOCATE PREPARE sentencia;
    END IF;
END//
DELIMITER ;

CALL migrar_estado('unidad', 'ck_unidad_estado', '''DESOCUPADA'',''OCUPADA'',''EN_REMODELACION''', 1);
CALL migrar_estado('tipo_documento', 'ck_tipo_documento_estado', '''ACTIVO'',''INACTIVO''', 1);
CALL migrar_estado('empleado', 'ck_empleado_estado', '''ACTIVO'',''INACTIVO''', 1);
CALL migrar_estado('area_comun', 'ck_area_estado', '''ACTIVA'',''INACTIVA'',''MANTENIMIENTO''', 1);
CALL migrar_estado('periodo', 'ck_periodo_estado', '''ABIERTO'',''LIQUIDADO'',''CERRADO''', 1);
CALL migrar_estado('recibo', 'ck_recibo_estado', '''PENDIENTE'',''PARCIAL'',''PAGADO'',''VENCIDO''', 1);
CALL migrar_estado('pago', 'ck_pago_estado', '''EN_REVISION'',''VALIDADO'',''RECHAZADO''', 1);
CALL migrar_estado('usuario', 'ck_usuario_estado', '''PENDIENTE'',''ACTIVO'',''INACTIVO''', 1);
CALL migrar_estado('permiso', 'ck_permiso_estado', '''ACTIVO'',''INACTIVO''', 1);

SET @incidencia_textual = EXISTS (SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'incidencia' AND COLUMN_NAME = 'estado'
      AND DATA_TYPE IN ('varchar', 'char', 'enum'));
SET @ddl = IF(@incidencia_textual AND EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
    WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'incidencia' AND CONSTRAINT_NAME = 'ck_incidencia_cierre'),
    'ALTER TABLE incidencia DROP CHECK ck_incidencia_cierre', 'DO 0');
PREPARE sentencia FROM @ddl; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;
CALL migrar_estado('incidencia', 'ck_incidencia_estado', '''ABIERTA'',''EN_ATENCION'',''RESUELTA''', 1);
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'incidencia')
    AND NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS
        WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'incidencia' AND CONSTRAINT_NAME = 'ck_incidencia_cierre'),
    'ALTER TABLE incidencia ADD CONSTRAINT ck_incidencia_cierre CHECK ((estado = 3) = (cerrada IS NOT NULL))', 'DO 0');
PREPARE sentencia FROM @ddl; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;
DROP PROCEDURE migrar_estado;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'unidad' AND COLUMN_NAME = 'precio'),
    'DO 0',
    'ALTER TABLE unidad ADD precio DECIMAL(10,2) NULL,
       ADD estado_limpieza TINYINT NOT NULL DEFAULT 2,
       ADD capacidad INT NULL,
       ADD descripcion VARCHAR(500) NULL,
       ADD CONSTRAINT ck_unidad_precio CHECK (precio > 0),
       ADD CONSTRAINT ck_unidad_limpieza CHECK (estado_limpieza IN (1, 2)),
       ADD CONSTRAINT ck_unidad_capacidad CHECK (capacidad BETWEEN 1 AND 999)');
PREPARE sentencia FROM @ddl; EXECUTE sentencia; DEALLOCATE PREPARE sentencia;

-- Amplía el tipo sin descartar los tipos de unidades existentes.
ALTER TABLE unidad DROP CHECK ck_unidad_tipo,
    ADD CONSTRAINT ck_unidad_tipo CHECK (tipo IN ('DEPARTAMENTO','CASA','LOCAL','ESTACIONAMIENTO','DEPOSITO','HABITACION'));

INSERT INTO rol (codigo, nombre, descripcion) VALUES
    ('RECEPCION', 'Recepcionista', 'Consulta unidades y reportes y registra personas y asignaciones'),
    ('LIMPIEZA', 'Personal de limpieza', 'Consulta unidades y actualiza su estado de limpieza'),
    ('PROPIETARIO', 'Propietario', 'Consulta las unidades con una relación de propiedad vigente')
ON DUPLICATE KEY UPDATE id_rol = rol.id_rol;

DROP TRIGGER IF EXISTS persona_documento_insert;
DROP TRIGGER IF EXISTS persona_documento_update;
DELIMITER //
CREATE TRIGGER persona_documento_insert BEFORE INSERT ON persona FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM tipo_documento t WHERE t.codigo = NEW.tipo_documento AND t.estado = 1
                   AND REGEXP_LIKE(NEW.nro_documento, t.patron, 'c')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El documento no cumple el formato de su tipo';
    END IF;
END//
CREATE TRIGGER persona_documento_update BEFORE UPDATE ON persona FOR EACH ROW
BEGIN
    IF (NOT (NEW.tipo_documento <=> OLD.tipo_documento) OR NOT (NEW.nro_documento <=> OLD.nro_documento))
       AND NOT EXISTS (SELECT 1 FROM tipo_documento t WHERE t.codigo = NEW.tipo_documento AND t.estado = 1
                       AND REGEXP_LIKE(NEW.nro_documento, t.patron, 'c')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El documento no cumple el formato de su tipo';
    END IF;
END//
DELIMITER ;

CREATE OR REPLACE VIEW v_estado_cuenta AS
SELECT c.nombre AS condominio, b.nombre AS bloque, u.numero AS unidad,
       COUNT(*) AS recibos_pendientes, SUM(r.saldo) AS deuda_total, SUM(r.mora) AS mora_total
FROM recibo r JOIN unidad u ON u.id = r.id_unidad
JOIN bloque b ON b.id = u.id_bloque JOIN condominio c ON c.id = b.id_condominio
WHERE r.estado <> 3
GROUP BY c.id, c.nombre, b.id, b.nombre, u.id, u.numero;
SET SESSION sql_safe_updates = @modo_actualizaciones;
