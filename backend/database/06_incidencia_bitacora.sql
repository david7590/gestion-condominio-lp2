-- Tablas de operación y auditoría para una instalación existente.
USE condominios_db;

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
