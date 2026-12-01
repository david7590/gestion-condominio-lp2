-- HabitadEX. Instalación de demostración MySQL 8. Ejecutar una vez en un esquema vacío.
CREATE DATABASE IF NOT EXISTS condominios_academico CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE condominios_academico;

-- =====================================================================
--  MÓDULO 1 · ESTRUCTURA
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. condominio: datos generales, fiscales y de la administración.
--    También guarda las reglas de cobro (día de vencimiento y mora).
-- ---------------------------------------------------------------------
CREATE TABLE condominio (
    id                     BIGINT        NOT NULL AUTO_INCREMENT,
    nombre                 VARCHAR(100)  NOT NULL,
    ruc                    VARCHAR(11)   NOT NULL                COMMENT 'Identificación fiscal (11 dígitos)',
    direccion              VARCHAR(200)  NOT NULL,
    distrito               VARCHAR(60)   NULL,
    telefono               VARCHAR(15)   NULL,
    correo                 VARCHAR(100)  NULL,
    -- Administración
    administrador          VARCHAR(120)  NOT NULL                COMMENT 'Nombre del administrador o empresa administradora',
    telefono_admin         VARCHAR(15)   NULL,
    correo_admin           VARCHAR(100)  NULL,
    -- Datos para que los residentes paguen
    banco                  VARCHAR(60)   NULL,
    nro_cuenta             VARCHAR(30)   NULL,
    -- Reglas de cobro
    dia_vencimiento        INT           NOT NULL DEFAULT 15     COMMENT 'Día del mes en que vence el recibo',
    tasa_mora              DECIMAL(5,2)  NOT NULL DEFAULT 1.00   COMMENT '% de mora por cada mes (o fracción) de atraso',
    PRIMARY KEY (id),
    CONSTRAINT uk_condominio_ruc  UNIQUE (ruc),
    CONSTRAINT ck_condominio_ruc  CHECK (ruc REGEXP '^(10|15|17|20)[0-9]{9}$'),
    CONSTRAINT ck_condominio_tel  CHECK (telefono IS NULL OR telefono REGEXP '^[0-9]{7,9}$'),
    CONSTRAINT ck_condominio_tel2 CHECK (telefono_admin IS NULL OR telefono_admin REGEXP '^[0-9]{7,9}$'),
    CONSTRAINT ck_condominio_dia  CHECK (dia_vencimiento BETWEEN 1 AND 28),
    CONSTRAINT ck_condominio_mora CHECK (tasa_mora BETWEEN 0 AND 10)
) ENGINE = InnoDB COMMENT = 'Condominio y su administración';

-- ---------------------------------------------------------------------
-- 2. bloque: divisiones internas (torre, manzana, bloque o sector).
--    Un condominio sin divisiones usa un único bloque (p. ej. "ÚNICO").
-- ---------------------------------------------------------------------
CREATE TABLE bloque (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    id_condominio  BIGINT        NOT NULL,
    nombre         VARCHAR(40)   NOT NULL                COMMENT 'Ej.: Torre A, Manzana B',
    tipo           VARCHAR(10)   NOT NULL DEFAULT 'TORRE',
    nro_pisos      INT           NULL,
    descripcion    VARCHAR(200)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_bloque_condominio_nombre UNIQUE (id_condominio, nombre),
    CONSTRAINT fk_bloque_condominio FOREIGN KEY (id_condominio) REFERENCES condominio (id),
    CONSTRAINT ck_bloque_tipo  CHECK (tipo IN ('TORRE', 'MANZANA', 'BLOQUE', 'SECTOR')),
    CONSTRAINT ck_bloque_pisos CHECK (nro_pisos IS NULL OR nro_pisos BETWEEN 1 AND 99)
) ENGINE = InnoDB COMMENT = 'Torres / manzanas / bloques';

-- ---------------------------------------------------------------------
-- 3. unidad: departamento, casa, local, estacionamiento o depósito.
--    alicuota = % de participación con el que paga los gastos comunes.
--    La suma de alícuotas de un condominio debe ser 100 % para liquidar.
-- ---------------------------------------------------------------------
CREATE TABLE unidad (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    id_bloque  BIGINT        NOT NULL,
    numero     VARCHAR(10)   NOT NULL                COMMENT 'Ej.: 101, E-12, D-03',
    piso       INT           NULL,
    tipo       VARCHAR(15)   NOT NULL,
    area_m2    DECIMAL(8,2)  NOT NULL                COMMENT 'Metraje',
    alicuota   DECIMAL(7,4)  NOT NULL                COMMENT '% de participación en los gastos',
    estado     TINYINT   NOT NULL DEFAULT  1,
    proyectada BOOLEAN NOT NULL DEFAULT FALSE,
    mora BOOLEAN NOT NULL DEFAULT FALSE,
    precio DECIMAL(10,2) NULL,
    estado_limpieza TINYINT NOT NULL DEFAULT 2,
    capacidad INT NULL,
    descripcion VARCHAR(500) NULL,
    CONSTRAINT ck_unidad_precio CHECK (precio > 0),
    CONSTRAINT ck_unidad_limpieza CHECK (estado_limpieza IN (1, 2)),
    CONSTRAINT ck_unidad_capacidad CHECK (capacidad BETWEEN 1 AND 999),
    PRIMARY KEY (id),
    CONSTRAINT uk_unidad_bloque_numero UNIQUE (id_bloque, numero),
    CONSTRAINT fk_unidad_bloque FOREIGN KEY (id_bloque) REFERENCES bloque (id),
    CONSTRAINT ck_unidad_tipo     CHECK (tipo IN ('DEPARTAMENTO', 'CASA', 'LOCAL', 'ESTACIONAMIENTO', 'DEPOSITO', 'HABITACION')),
    CONSTRAINT ck_unidad_estado   CHECK (estado BETWEEN 1 AND 3),
    CONSTRAINT ck_unidad_area     CHECK (area_m2 > 0),
    CONSTRAINT ck_unidad_alicuota CHECK (alicuota > 0 AND alicuota <= 100)
) ENGINE = InnoDB COMMENT = 'Unidades inmobiliarias';


-- =====================================================================
--  MÓDULO 2 · PERSONAS Y ROLES
-- =====================================================================

-- ---------------------------------------------------------------------
-- 4. tipo_documento: catálogo de documentos de identidad y su formato.
--    El patrón lo usan el servidor, el navegador y los disparadores de persona.
-- ---------------------------------------------------------------------
CREATE TABLE tipo_documento (
    id_tipo_documento  BIGINT        NOT NULL AUTO_INCREMENT,
    codigo             VARCHAR(10)   NOT NULL,
    nombre             VARCHAR(80)   NOT NULL,
    patron             VARCHAR(120)  NOT NULL                COMMENT 'Expresión regular válida en MySQL y JavaScript',
    indicacion         VARCHAR(120)  NOT NULL                COMMENT 'Lo que se le muestra al usuario',
    solo_digitos       BOOLEAN       NOT NULL DEFAULT FALSE,
    estado             TINYINT    NOT NULL DEFAULT  1,
    PRIMARY KEY (id_tipo_documento),
    CONSTRAINT uk_tipo_documento_codigo UNIQUE (codigo),
    CONSTRAINT ck_tipo_documento_estado CHECK (estado BETWEEN 1 AND 2)
) ENGINE = InnoDB COMMENT = 'Tipos de documento de identidad';

-- ---------------------------------------------------------------------
-- 5. persona: propietarios, inquilinos, familiares, empleados y usuarios.
--    Es la única fuente de nombre, documento, teléfono y correo.
-- ---------------------------------------------------------------------
CREATE TABLE persona (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    tipo_documento  VARCHAR(10)   NOT NULL                COMMENT 'Código del catálogo tipo_documento',
    nro_documento   VARCHAR(15)   NOT NULL                COMMENT 'Su formato lo define el catálogo',
    nombres         VARCHAR(80)   NOT NULL,
    apellidos       VARCHAR(80)   NOT NULL,
    telefono        VARCHAR(15)   NULL,
    correo          VARCHAR(190)  NULL                    COMMENT 'Obligatorio si la persona tiene cuenta',
    PRIMARY KEY (id),
    CONSTRAINT uk_persona_documento UNIQUE (tipo_documento, nro_documento),
    CONSTRAINT uk_persona_correo    UNIQUE (correo),
    CONSTRAINT fk_persona_tipo_documento FOREIGN KEY (tipo_documento) REFERENCES tipo_documento (codigo),
    CONSTRAINT ck_persona_tel CHECK (telefono IS NULL OR telefono REGEXP '^[0-9]{7,9}$')
) ENGINE = InnoDB COMMENT = 'Personas';

-- ---------------------------------------------------------------------
-- 6. unidad_persona: vínculo de una persona con una unidad en el tiempo.
--    rol: PROPIETARIO, INQUILINO (residente que alquila) o FAMILIAR.
--    Sin fecha_fin = vínculo vigente; con fecha_fin = historial.
--    responsable_pago = a nombre de quién se emite el recibo de la unidad.
-- ---------------------------------------------------------------------
CREATE TABLE unidad_persona (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    id_unidad             BIGINT        NOT NULL,
    id_persona            BIGINT        NOT NULL,
    rol                   VARCHAR(12)   NOT NULL,
    reside                BIT(1)        NOT NULL DEFAULT 1     COMMENT '1 = vive en la unidad',
    responsable_pago      BIT(1)        NOT NULL DEFAULT 0,
    porcentaje_propiedad  DECIMAL(5,2)  NULL                   COMMENT 'Solo propietarios (copropiedad)',
    fecha_inicio          DATE          NOT NULL,
    fecha_fin             DATE          NULL                   COMMENT 'NULL = vínculo vigente',
    observacion           VARCHAR(200)  NULL,
    unidad_responsable_vigente BIGINT GENERATED ALWAYS AS (
        CASE WHEN responsable_pago = b'1' AND fecha_fin IS NULL THEN id_unidad END
    ) VIRTUAL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_unidad_responsable_vigente (unidad_responsable_vigente),
    CONSTRAINT fk_up_unidad  FOREIGN KEY (id_unidad)  REFERENCES unidad (id),
    CONSTRAINT fk_up_persona FOREIGN KEY (id_persona) REFERENCES persona (id),
    CONSTRAINT ck_up_rol     CHECK (rol IN ('PROPIETARIO', 'INQUILINO', 'FAMILIAR')),
    CONSTRAINT ck_up_porc    CHECK (porcentaje_propiedad IS NULL OR (porcentaje_propiedad > 0 AND porcentaje_propiedad <= 100)),
    CONSTRAINT ck_up_fechas  CHECK (fecha_fin IS NULL OR fecha_fin >= fecha_inicio),
    INDEX idx_up_vigente (id_unidad, fecha_fin)
) ENGINE = InnoDB COMMENT = 'Relación unidad-persona (propietario / inquilino / familiar)';


-- =====================================================================
--  MÓDULO 3 · FINANCIERO
-- =====================================================================

-- ---------------------------------------------------------------------
-- 7. categoria_gasto: luz común, agua, vigilancia, limpieza, ascensores...
-- ---------------------------------------------------------------------
CREATE TABLE categoria_gasto (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    nombre       VARCHAR(60)   NOT NULL,
    descripcion  VARCHAR(200)  NULL,
    activa       BIT(1)        NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    CONSTRAINT uk_categoria_nombre UNIQUE (nombre)
) ENGINE = InnoDB COMMENT = 'Tipos de gasto común';

-- ---------------------------------------------------------------------
-- 8. proveedor: empresas que emiten las facturas.
-- ---------------------------------------------------------------------
CREATE TABLE proveedor (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    id_categoria         BIGINT        NULL                  COMMENT 'Servicio principal que brinda',
    razon_social         VARCHAR(150)  NOT NULL,
    ruc                  VARCHAR(11)   NOT NULL,
    contacto             VARCHAR(100)  NULL,
    telefono             VARCHAR(15)   NULL,
    correo               VARCHAR(100)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_proveedor_ruc UNIQUE (ruc),
    CONSTRAINT fk_proveedor_categoria FOREIGN KEY (id_categoria) REFERENCES categoria_gasto (id),
    CONSTRAINT ck_proveedor_ruc CHECK (ruc REGEXP '^(10|15|17|20)[0-9]{9}$'),
    CONSTRAINT ck_proveedor_tel CHECK (telefono IS NULL OR telefono REGEXP '^[0-9]{7,9}$')
) ENGINE = InnoDB COMMENT = 'Proveedores de servicios';

-- ---------------------------------------------------------------------
-- 9. periodo: el mes de cobro de un condominio.
--    ABIERTO   -> se registran los gastos del mes.
--    LIQUIDADO -> el sistema ya prorrateó los gastos y emitió los recibos.
--    CERRADO   -> periodo terminado, ya no se puede revertir.
-- ---------------------------------------------------------------------
CREATE TABLE periodo (
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    id_condominio      BIGINT         NOT NULL,
    anio               INT            NOT NULL,
    mes                INT            NOT NULL,
    metodo_reparto     VARCHAR(15)    NOT NULL DEFAULT 'ALICUOTA' COMMENT 'ALICUOTA = según %, PARTES_IGUALES = tarifa fija',
    fecha_emision      DATE           NULL                         COMMENT 'Se llena al liquidar',
    fecha_vencimiento  DATE           NOT NULL,
    total_gastos       DECIMAL(12,2)  NOT NULL DEFAULT 0.00        COMMENT 'Se calcula al liquidar',
    estado             TINYINT    NOT NULL DEFAULT  1,
    PRIMARY KEY (id),
    CONSTRAINT uk_periodo UNIQUE (id_condominio, anio, mes),
    CONSTRAINT fk_periodo_condominio FOREIGN KEY (id_condominio) REFERENCES condominio (id),
    CONSTRAINT ck_periodo_mes     CHECK (mes BETWEEN 1 AND 12),
    CONSTRAINT ck_periodo_anio    CHECK (anio BETWEEN 2000 AND 2100),
    CONSTRAINT ck_periodo_metodo  CHECK (metodo_reparto IN ('ALICUOTA', 'PARTES_IGUALES')),
    CONSTRAINT ck_periodo_estado  CHECK (estado BETWEEN 1 AND 3)
) ENGINE = InnoDB COMMENT = 'Periodo (mes) de cobro';

-- ---------------------------------------------------------------------
-- 10. gasto: facturas del mes que paga la administración (paso 1).
-- ---------------------------------------------------------------------
CREATE TABLE gasto (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    id_periodo     BIGINT         NOT NULL,
    id_categoria   BIGINT         NOT NULL,
    id_proveedor   BIGINT         NULL,
    descripcion    VARCHAR(150)   NOT NULL,
    nro_factura    VARCHAR(20)    NULL,
    fecha_emision  DATE           NOT NULL,
    monto          DECIMAL(10,2)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_gasto_periodo   FOREIGN KEY (id_periodo)   REFERENCES periodo (id),
    CONSTRAINT fk_gasto_categoria FOREIGN KEY (id_categoria) REFERENCES categoria_gasto (id),
    CONSTRAINT fk_gasto_proveedor FOREIGN KEY (id_proveedor) REFERENCES proveedor (id),
    CONSTRAINT ck_gasto_monto     CHECK (monto > 0),
    INDEX idx_gasto_fecha (fecha_emision)
) ENGINE = InnoDB COMMENT = 'Gastos (facturas) del periodo';

-- ---------------------------------------------------------------------
-- 11. recibo: deuda mensual de cada unidad, generada al liquidar (paso 2).
--     total = subtotal + mora      saldo = total - monto_pagado
--     Solo cuentan los pagos VALIDADOS. Los importes se guardan porque son
--     la deuda emitida ese mes (historial), y los CHECK impiden que se descuadren.
-- ---------------------------------------------------------------------
CREATE TABLE recibo (
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    id_periodo         BIGINT         NOT NULL,
    id_unidad          BIGINT         NOT NULL,
    id_responsable     BIGINT         NULL                  COMMENT 'Persona a cuyo nombre sale el recibo',
    nro_recibo         VARCHAR(20)    NOT NULL,
    alicuota_aplicada  DECIMAL(7,4)   NOT NULL,
    fecha_emision      DATE           NOT NULL,
    fecha_vencimiento  DATE           NOT NULL,
    fecha_pago         DATE           NULL,
    subtotal           DECIMAL(10,2)  NOT NULL,
    mora               DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    total              DECIMAL(10,2)  NOT NULL,
    monto_pagado       DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    saldo              DECIMAL(10,2)  NOT NULL,
    estado             TINYINT    NOT NULL DEFAULT  1,
    PRIMARY KEY (id),
    CONSTRAINT uk_recibo_nro     UNIQUE (nro_recibo),
    CONSTRAINT uk_recibo_unidad  UNIQUE (id_periodo, id_unidad),
    CONSTRAINT fk_recibo_periodo     FOREIGN KEY (id_periodo)     REFERENCES periodo (id),
    CONSTRAINT fk_recibo_unidad      FOREIGN KEY (id_unidad)      REFERENCES unidad (id),
    CONSTRAINT fk_recibo_responsable FOREIGN KEY (id_responsable) REFERENCES persona (id),
    CONSTRAINT ck_recibo_estado  CHECK (estado BETWEEN 1 AND 5),
    CONSTRAINT ck_recibo_montos  CHECK (subtotal >= 0 AND mora >= 0 AND monto_pagado >= 0 AND saldo >= 0),
    CONSTRAINT ck_recibo_total   CHECK (total = subtotal + mora),
    CONSTRAINT ck_recibo_saldo   CHECK (saldo = GREATEST(total - monto_pagado, 0)),
    INDEX idx_recibo_estado (estado)
) ENGINE = InnoDB COMMENT = 'Recibo / cuota mensual por unidad';

-- ---------------------------------------------------------------------
-- 12. recibo_detalle: cuánto le toca a la unidad de cada categoría.
--     monto = total_categoria x alicuota / 100  (o partes iguales)
-- ---------------------------------------------------------------------
CREATE TABLE recibo_detalle (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    id_recibo        BIGINT         NOT NULL,
    id_categoria     BIGINT         NOT NULL,
    total_categoria  DECIMAL(12,2)  NOT NULL   COMMENT 'Gasto total del condominio en esa categoría',
    monto            DECIMAL(10,2)  NOT NULL   COMMENT 'Parte que le toca a la unidad',
    PRIMARY KEY (id),
    CONSTRAINT uk_detalle UNIQUE (id_recibo, id_categoria),
    CONSTRAINT fk_detalle_recibo    FOREIGN KEY (id_recibo)    REFERENCES recibo (id) ON DELETE CASCADE,
    CONSTRAINT fk_detalle_categoria FOREIGN KEY (id_categoria) REFERENCES categoria_gasto (id)
) ENGINE = InnoDB COMMENT = 'Detalle del recibo por categoría de gasto';

-- ---------------------------------------------------------------------
-- 13. pago: abono del residente con su comprobante (paso 3).
--     EN_REVISION -> lo subió el residente, falta validar.
--     VALIDADO    -> la administración lo aprobó: descuenta del saldo.
--     RECHAZADO   -> comprobante inválido (se indica el motivo).
-- ---------------------------------------------------------------------
CREATE TABLE pago (
    id                 BIGINT         NOT NULL AUTO_INCREMENT,
    id_recibo          BIGINT         NOT NULL,
    id_persona         BIGINT         NULL                 COMMENT 'Quién pagó',
    fecha_pago         DATETIME       NOT NULL,
    monto              DECIMAL(10,2)  NOT NULL,
    metodo_pago        VARCHAR(15)    NOT NULL,
    nro_operacion      VARCHAR(30)    NULL,
    comprobante        VARCHAR(150)   NULL                 COMMENT 'Nombre del archivo subido (imagen o PDF)',
    estado             TINYINT    NOT NULL DEFAULT  1,
    fecha_validacion   DATETIME       NULL,
    observacion        VARCHAR(200)   NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_pago_recibo  FOREIGN KEY (id_recibo)  REFERENCES recibo (id),
    CONSTRAINT fk_pago_persona FOREIGN KEY (id_persona) REFERENCES persona (id),
    CONSTRAINT ck_pago_metodo  CHECK (metodo_pago IN ('EFECTIVO', 'TRANSFERENCIA', 'DEPOSITO', 'TARJETA', 'YAPE_PLIN')),
    CONSTRAINT ck_pago_estado  CHECK (estado BETWEEN 1 AND 3),
    CONSTRAINT ck_pago_monto   CHECK (monto > 0),
    INDEX idx_pago_estado (estado),
    INDEX idx_pago_fecha (fecha_pago)
) ENGINE = InnoDB COMMENT = 'Pagos / abonos';


-- =====================================================================
--  MÓDULO 4 · OPERACIÓN (complementarios)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 14. empleado: personal del condominio (vigilancia, limpieza...).
-- ---------------------------------------------------------------------
CREATE TABLE empleado (
    id                  BIGINT         NOT NULL AUTO_INCREMENT,
    id_condominio       BIGINT         NOT NULL,
    id_persona          BIGINT         NOT NULL,
    cargo               VARCHAR(50)    NOT NULL,
    turno               VARCHAR(10)    NOT NULL DEFAULT 'MANANA',
    fecha_contratacion  DATE           NOT NULL,
    sueldo              DECIMAL(10,2)  NOT NULL,
    estado              TINYINT    NOT NULL DEFAULT  1,
    PRIMARY KEY (id),
    CONSTRAINT uk_empleado_persona UNIQUE (id_condominio, id_persona),
    CONSTRAINT fk_empleado_condominio FOREIGN KEY (id_condominio) REFERENCES condominio (id),
    CONSTRAINT fk_empleado_persona    FOREIGN KEY (id_persona)    REFERENCES persona (id),
    CONSTRAINT ck_empleado_turno  CHECK (turno IN ('MANANA', 'TARDE', 'NOCHE', 'ROTATIVO')),
    CONSTRAINT ck_empleado_estado CHECK (estado BETWEEN 1 AND 2),
    CONSTRAINT ck_empleado_sueldo CHECK (sueldo >= 0)
) ENGINE = InnoDB COMMENT = 'Empleados';

-- ---------------------------------------------------------------------
-- 15. area_comun: piscina, salón de eventos, gimnasio...
-- ---------------------------------------------------------------------
CREATE TABLE area_comun (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    id_condominio  BIGINT         NOT NULL,
    nombre         VARCHAR(80)    NOT NULL,
    capacidad      INT            NOT NULL,
    tarifa         DECIMAL(10,2)  NOT NULL DEFAULT 0.00,
    estado         TINYINT    NOT NULL DEFAULT  1,
    PRIMARY KEY (id),
    CONSTRAINT uk_area_nombre UNIQUE (id_condominio, nombre),
    CONSTRAINT fk_area_condominio FOREIGN KEY (id_condominio) REFERENCES condominio (id),
    CONSTRAINT ck_area_estado    CHECK (estado BETWEEN 1 AND 3),
    CONSTRAINT ck_area_capacidad CHECK (capacidad >= 1),
    CONSTRAINT ck_area_tarifa    CHECK (tarifa >= 0)
) ENGINE = InnoDB COMMENT = 'Áreas comunes';


-- =====================================================================
--  MÓDULO 5 · CUENTAS DE USUARIO
-- =====================================================================

-- ---------------------------------------------------------------------
-- 16. rol: los tres roles fijos del sistema.
--     ADMIN     todo, incluidas las cuentas y las acciones que borran
--     OPERADOR  registra y edita, no borra
--     CONSULTA  solo consulta
-- ---------------------------------------------------------------------
CREATE TABLE rol (
    id_rol       BIGINT        NOT NULL AUTO_INCREMENT,
    codigo       VARCHAR(20)   NOT NULL,
    nombre       VARCHAR(60)   NOT NULL,
    descripcion  VARCHAR(200)  NOT NULL,
    PRIMARY KEY (id_rol),
    CONSTRAINT uk_rol_codigo UNIQUE (codigo)
) ENGINE = InnoDB COMMENT = 'Roles de usuario';

-- ---------------------------------------------------------------------
-- 17. usuario: cuenta con correo de acceso propio. Solo ADMIN tiene
--     id_persona nulo. Los demás roles conservan su ficha de persona.
--     PENDIENTE = se registró y espera que un administrador la active.
-- ---------------------------------------------------------------------
CREATE TABLE usuario (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    id_persona      BIGINT        NULL,
    correo          VARCHAR(190)  NOT NULL,
    nombre          VARCHAR(160)  NOT NULL DEFAULT 'Administrador',
    clave_hash      VARCHAR(180)  NOT NULL                COMMENT 'Nunca la contraseña en texto',
    rol             VARCHAR(20)   NOT NULL DEFAULT 'CONSULTA',
    estado          TINYINT   NOT NULL DEFAULT  1,
    version_sesion  BIGINT        NOT NULL DEFAULT 0      COMMENT 'Sube al cambiar la clave o el estado: cierra las sesiones abiertas',
    creado          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ultimo_acceso   DATETIME      NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_usuario_persona UNIQUE (id_persona),
    CONSTRAINT uk_usuario_correo  UNIQUE (correo),
    CONSTRAINT fk_usuario_persona FOREIGN KEY (id_persona) REFERENCES persona (id),
    CONSTRAINT fk_usuario_rol     FOREIGN KEY (rol)        REFERENCES rol (codigo),
    CONSTRAINT ck_usuario_estado  CHECK (estado BETWEEN 1 AND 3),
    CONSTRAINT ck_usuario_rol_persona CHECK (
        (rol = 'ADMIN' AND id_persona IS NULL) OR (rol <> 'ADMIN' AND id_persona IS NOT NULL)
    ),
    -- Solo se acepta un hash PBKDF2-SHA256 (sal:derivada en Base64), nunca una contraseña en texto
    CONSTRAINT ck_usuario_hash    CHECK (clave_hash REGEXP '^[A-Za-z0-9+/]{22}==:[A-Za-z0-9+/]{43}=$'),
    INDEX idx_usuario_estado (estado)
) ENGINE = InnoDB COMMENT = 'Cuentas de usuario';


CREATE TABLE IF NOT EXISTS `bitacora` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `fecha` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `id_usuario` bigint DEFAULT NULL,
  `actor` varchar(170) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `accion` varchar(40) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `metodo` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `ruta` varchar(240) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `entidad` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id_registro` bigint DEFAULT NULL,
  `estado_http` smallint NOT NULL,
  `cambios` json DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_bitacora_fecha` (`fecha`,`id`),
  KEY `idx_bitacora_usuario_fecha` (`id_usuario`,`fecha`),
  KEY `idx_bitacora_accion_fecha` (`accion`,`fecha`),
  CONSTRAINT `fk_bitacora_usuario` FOREIGN KEY (`id_usuario`) REFERENCES `usuario` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `incidencia` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `id_condominio` bigint NOT NULL,
  `id_gasto` bigint DEFAULT NULL,
  `titulo` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `ubicacion` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `descripcion` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `encargado` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `prioridad` varchar(6) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL,
  `estado` tinyint NOT NULL DEFAULT '1',
  `registrada` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `cerrada` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_incidencia_gasto` (`id_gasto`),
  KEY `idx_incidencia_condominio` (`id_condominio`,`estado`,`prioridad`),
  CONSTRAINT `fk_incidencia_condominio` FOREIGN KEY (`id_condominio`) REFERENCES `condominio` (`id`),
  CONSTRAINT `fk_incidencia_gasto` FOREIGN KEY (`id_gasto`) REFERENCES `gasto` (`id`),
  CONSTRAINT `ck_incidencia_cierre` CHECK (((`estado` = 3) = (`cerrada` is not null))),
  CONSTRAINT `ck_incidencia_estado` CHECK ((`estado` between 1 and 3)),
  CONSTRAINT `ck_incidencia_prioridad` CHECK ((`prioridad` in (_utf8mb4'BAJA',_utf8mb4'MEDIA',_utf8mb4'ALTA')))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================================
--  Reglas que dependen de otra tabla (un CHECK no puede leer otra tabla)
-- =====================================================================
DELIMITER //
-- El número de documento debe cumplir el patrón de su tipo en el catálogo.
CREATE TRIGGER persona_documento_insert BEFORE INSERT ON persona FOR EACH ROW
BEGIN
    IF NOT EXISTS (SELECT 1 FROM tipo_documento t WHERE t.codigo = NEW.tipo_documento AND t.estado = 1
                     AND REGEXP_LIKE(NEW.nro_documento, t.patron, 'c')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El documento no cumple el formato de su tipo';
    END IF;
END//
CREATE TRIGGER persona_documento_update BEFORE UPDATE ON persona FOR EACH ROW
BEGIN
    IF NEW.correo IS NULL AND EXISTS (SELECT 1 FROM usuario u WHERE u.id_persona = OLD.id) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Una persona con cuenta debe conservar su correo';
    END IF;
    IF (NOT (NEW.tipo_documento <=> OLD.tipo_documento) OR NOT (NEW.nro_documento <=> OLD.nro_documento))
       AND NOT EXISTS (SELECT 1 FROM tipo_documento t WHERE t.codigo = NEW.tipo_documento AND t.estado = 1
                         AND REGEXP_LIKE(NEW.nro_documento, t.patron, 'c')) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'El documento no cumple el formato de su tipo';
    END IF;
END//
-- Conserva el correo de acceso cuando se edita una ficha vinculada.
CREATE TRIGGER persona_correo_usuario_update AFTER UPDATE ON persona FOR EACH ROW
BEGIN
    IF NOT (CAST(NEW.correo AS BINARY) <=> CAST(OLD.correo AS BINARY)) THEN
        IF NULLIF(TRIM(NEW.correo), '') IS NULL
           AND EXISTS (SELECT 1 FROM usuario WHERE id_persona = NEW.id) THEN
            SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Una persona con cuenta debe conservar su correo';
        END IF;
        UPDATE usuario SET correo = LOWER(TRIM(NEW.correo)) WHERE id_persona = NEW.id;
    END IF;
END//
DELIMITER ;


-- =====================================================================
--  Catálogos iniciales
-- =====================================================================
INSERT INTO tipo_documento (codigo, nombre, patron, indicacion, solo_digitos) VALUES
    ('DNI',       'DNI',                  '^[0-9]{8}$',               '8 números',                               TRUE),
    ('CE',        'Carné de extranjería', '^[0-9]{9,12}$',            'De 9 a 12 números',                       TRUE),
    ('PASAPORTE', 'Pasaporte',            '^[A-Z0-9]{6,12}$',         'De 6 a 12 letras o números',              FALSE),
    ('RUC',       'RUC',                  '^(10|15|17|20)[0-9]{9}$',  '11 números; empieza con 10, 15, 17 o 20', TRUE);

INSERT INTO rol (codigo, nombre, descripcion) VALUES
    ('ADMIN',    'Administrador', 'Todo el sistema: registra, edita, elimina, revierte liquidaciones y gestiona cuentas'),
    ('OPERADOR', 'Operador',      'Registra y edita en todos los módulos; no elimina ni gestiona cuentas'),
    ('CONSULTA', 'Consulta',      'Solo consulta: ve los registros sin cambiarlos'),
    ('RECEPCION', 'Recepcionista', 'Consulta unidades y reportes y registra personas y asignaciones'),
    ('LIMPIEZA', 'Personal de limpieza', 'Consulta unidades y actualiza su estado de limpieza'),
    ('PROPIETARIO', 'Propietario', 'Consulta sus unidades con una relación de propiedad vigente'),
    ('RESIDENTE', 'Residente', 'Consulta sus unidades y recibos y registra comprobantes propios');

INSERT INTO categoria_gasto (nombre, descripcion) VALUES
  ('Luz áreas comunes', 'Energía eléctrica de pasillos, jardines y bombas'),
  ('Agua',              'Consumo de agua común'),
  ('Vigilancia',        'Servicio de seguridad'),
  ('Limpieza',          'Limpieza de áreas comunes'),
  ('Ascensores',        'Mantenimiento de ascensores'),
  ('Jardinería',        'Mantenimiento de jardines'),
  ('Administración',    'Honorarios de la administración');


-- =====================================================================
--  Vistas de consulta (útiles en Workbench)
-- =====================================================================

-- Suma de alícuotas por condominio (debe ser 100 para poder liquidar)
CREATE OR REPLACE VIEW v_alicuotas_condominio AS
SELECT c.id AS id_condominio, c.nombre AS condominio,
       COUNT(u.id) AS unidades, COALESCE(SUM(u.alicuota), 0) AS suma_alicuotas
FROM condominio c
LEFT JOIN bloque b ON b.id_condominio = c.id
LEFT JOIN unidad u ON u.id_bloque = b.id
GROUP BY c.id, c.nombre;

-- Ocupantes vigentes de cada unidad (sin fecha de fin)
CREATE OR REPLACE VIEW v_ocupantes_actuales AS
SELECT c.nombre AS condominio, b.nombre AS bloque, u.numero AS unidad,
       up.rol, CONCAT(p.nombres, ' ', p.apellidos) AS persona,
       p.telefono, up.responsable_pago, up.fecha_inicio
FROM unidad_persona up
JOIN unidad u     ON u.id = up.id_unidad
JOIN bloque b     ON b.id = u.id_bloque
JOIN condominio c ON c.id = b.id_condominio
JOIN persona p    ON p.id = up.id_persona
WHERE up.fecha_fin IS NULL;

-- Estado de cuenta: deuda pendiente por unidad
CREATE OR REPLACE VIEW v_estado_cuenta AS
SELECT c.nombre AS condominio, b.nombre AS bloque, u.numero AS unidad,
       COUNT(r.id) AS recibos_pendientes,
       SUM(r.saldo) AS deuda_total,
       SUM(r.mora)  AS mora_total
FROM recibo r
JOIN unidad u     ON u.id = r.id_unidad
JOIN bloque b     ON b.id = u.id_bloque
JOIN condominio c ON c.id = b.id_condominio
WHERE r.estado <> 3
GROUP BY c.nombre, b.nombre, u.numero;


-- ===== Verificación: debe mostrar 19 tablas y 3 vistas =====
SELECT table_type, COUNT(*) AS cantidad
FROM information_schema.tables
WHERE table_schema = 'condominios_db'
  AND table_name IN ('condominio','bloque','unidad','tipo_documento','persona','unidad_persona',
                     'categoria_gasto','proveedor','periodo','gasto','recibo','recibo_detalle','pago',
                     'empleado','area_comun','rol','usuario','bitacora','incidencia',
                     'v_alicuotas_condominio','v_ocupantes_actuales','v_estado_cuenta')
GROUP BY table_type;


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


-- Las incidencias existentes conservan su visibilidad para la administración.
ALTER TABLE incidencia
    ADD COLUMN id_reportante BIGINT NULL,
    ADD CONSTRAINT fk_incidencia_reportante FOREIGN KEY (id_reportante) REFERENCES persona(id) ON DELETE SET NULL;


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

-- Datos ficticios. Usar únicamente para pruebas.
START TRANSACTION;
SET @mes_anterior = DATE_SUB(CURRENT_DATE, INTERVAL 1 MONTH);
SET @emision = DATE_SUB(@mes_anterior, INTERVAL DAYOFMONTH(@mes_anterior) - 1 DAY);
SET @vencimiento = DATE_ADD(@emision, INTERVAL 14 DAY);

INSERT INTO condominio (id,nombre,ruc,direccion,administrador,tasa_mora)
VALUES (1,'Residencial Demo','20123456789','Avenida Principal 123','Administración Demo',0.00);
INSERT INTO bloque (id,id_condominio,nombre,nro_pisos) VALUES (1,1,'Torre A',1);

INSERT INTO unidad (id,id_bloque,numero,piso,tipo,area_m2,alicuota,estado,precio,mora) VALUES
    (1,1,'101',1,'DEPARTAMENTO',70.00,20.0000,2,150.00,FALSE),
    (2,1,'102',1,'DEPARTAMENTO',70.00,20.0000,2,150.00,FALSE),
    (3,1,'103',1,'DEPARTAMENTO',70.00,20.0000,2,150.00,FALSE),
    (4,1,'104',1,'DEPARTAMENTO',70.00,20.0000,2,150.00,FALSE),
    (5,1,'105',1,'DEPARTAMENTO',70.00,20.0000,2,150.00,TRUE);

INSERT INTO persona (id,tipo_documento,nro_documento,nombres,apellidos,telefono,correo) VALUES
    (1,'DNI','70000001','Ana','Rojas','900000001','residente1@example.test'),
    (2,'DNI','70000002','Beatriz','Rojas','900000002','residente2@example.test'),
    (3,'DNI','70000003','Carlos','Rojas','900000003','residente3@example.test'),
    (4,'DNI','70000004','Diana','Rojas','900000004','residente4@example.test'),
    (5,'DNI','70000005','Elena','Rojas','900000005','residente5@example.test');

INSERT INTO unidad_persona (id_unidad,id_persona,rol,reside,responsable_pago,fecha_inicio) VALUES
    (1,1,'PROPIETARIO',TRUE,TRUE,@emision),
    (2,2,'PROPIETARIO',TRUE,TRUE,@emision),
    (3,3,'PROPIETARIO',TRUE,TRUE,@emision),
    (4,4,'PROPIETARIO',TRUE,TRUE,@emision),
    (5,5,'PROPIETARIO',TRUE,TRUE,@emision);

-- Cuentas ficticias inactivas. Los hashes aleatorios no corresponden a ninguna clave compartida.
INSERT INTO usuario (id_persona,nombre,correo,clave_hash,rol,estado)
SELECT id, CONCAT(nombres, ' ', apellidos), correo,
       CONCAT(TO_BASE64(RANDOM_BYTES(16)), ':', TO_BASE64(RANDOM_BYTES(32))),
       'RESIDENTE', 3
FROM persona;

INSERT INTO periodo (id,id_condominio,anio,mes,fecha_emision,fecha_vencimiento,total_gastos,estado) VALUES
    (1,1,YEAR(@emision),MONTH(@emision),@emision,@vencimiento,500.00,2),
    (2,1,YEAR(CURRENT_DATE),MONTH(CURRENT_DATE),CURRENT_DATE,DATE_ADD(CURRENT_DATE, INTERVAL 15 DAY),100.00,2);

INSERT INTO recibo (id,id_periodo,id_unidad,id_responsable,nro_recibo,alicuota_aplicada,
    fecha_emision,fecha_vencimiento,subtotal,total,monto_pagado,saldo,estado,fecha_pago) VALUES
    (1,1,1,1,'DEMO-001',20.0000,@emision,@vencimiento,100.00,100.00,100.00,0.00,3,@vencimiento),
    (2,1,2,2,'DEMO-002',20.0000,@emision,@vencimiento,100.00,100.00,100.00,0.00,3,@vencimiento),
    (3,1,3,3,'DEMO-003',20.0000,@emision,@vencimiento,100.00,100.00,100.00,0.00,3,@vencimiento),
    (4,1,4,4,'DEMO-004',20.0000,@emision,@vencimiento,100.00,100.00,100.00,0.00,3,@vencimiento),
    (5,1,5,5,'DEMO-005',20.0000,@emision,@vencimiento,100.00,100.00,0.00,100.00,1,NULL),
    (6,2,1,1,'DEMO-006',20.0000,CURRENT_DATE,DATE_ADD(CURRENT_DATE, INTERVAL 15 DAY),100.00,100.00,100.00,0.00,3,CURRENT_DATE);

INSERT INTO pago (id_recibo,id_persona,fecha_pago,monto,metodo_pago,estado,fecha_validacion) VALUES
    (1,1,@vencimiento,100.00,'EFECTIVO',2,CURRENT_TIMESTAMP),
    (2,2,@vencimiento,100.00,'EFECTIVO',2,CURRENT_TIMESTAMP),
    (3,3,@vencimiento,100.00,'EFECTIVO',2,CURRENT_TIMESTAMP),
    (4,4,@vencimiento,100.00,'EFECTIVO',2,CURRENT_TIMESTAMP),
    (6,1,CURRENT_TIMESTAMP,100.00,'EFECTIVO',2,CURRENT_TIMESTAMP);
COMMIT;
