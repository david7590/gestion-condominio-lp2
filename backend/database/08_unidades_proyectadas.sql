USE condominios_db;

ALTER TABLE unidad ADD COLUMN proyectada BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE unidad u JOIN bloque b ON b.id = u.id_bloque
JOIN condominio c ON c.id = b.id_condominio
SET u.proyectada = TRUE
WHERE c.nombre = 'Residencial Los Pinos' AND b.nombre = 'Torre C'
  AND u.numero IN ('C51','C52','C53','C61','C62','C63','C64');
