package condominio.repositories;

import condominio.dto.OcupacionDto.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OcupacionRepository {
    private final JdbcClient db;

    public OcupacionRepository(JdbcClient db) {
        this.db = db;
    }

    private static final String ESTADO = """
            CASE WHEN u.estado = 3 THEN 3
                 WHEN EXISTS (SELECT 1 FROM unidad_persona v WHERE v.id_unidad = u.id
                              AND v.reside = 1 AND v.fecha_fin IS NULL) THEN 2
                 ELSE u.estado END
            """;

    public List<ResumenUnidad> listar(long usuario, boolean soloPropias, boolean verPrecio) {
        return db.sql("""
                SELECT u.id, u.numero, u.tipo, c.id AS id_condominio, c.nombre AS condominio, b.nombre AS bloque,
                       CASE WHEN :verPrecio THEN u.precio ELSE NULL END AS precio,
                       u.capacidad, u.estado_limpieza,
                """ + ESTADO + """
                       AS disponibilidad
                FROM unidad u JOIN bloque b ON b.id = u.id_bloque
                JOIN condominio c ON c.id = b.id_condominio
                WHERE NOT :soloPropias OR EXISTS (
                    SELECT 1 FROM unidad_persona v JOIN usuario cuenta ON cuenta.id_persona = v.id_persona
                    WHERE v.id_unidad = u.id AND cuenta.id = :cuenta AND (v.rol = 'PROPIETARIO' OR (cuenta.rol = 'RESIDENTE' AND v.reside = 1))
                          AND v.fecha_fin IS NULL
                )
                ORDER BY c.nombre, b.nombre, u.numero, u.id
                """).param("cuenta", usuario).param("soloPropias", soloPropias)
                .param("verPrecio", verPrecio)
                .query((rs, i) -> new ResumenUnidad(rs.getLong("id"), rs.getString("numero"), rs.getString("tipo"),
                        rs.getLong("id_condominio"), rs.getString("condominio"), rs.getString("bloque"), rs.getBigDecimal("precio"),
                        rs.getObject("capacidad", Integer.class), rs.getInt("estado_limpieza"),
                        rs.getInt("disponibilidad"))).list();
    }

    public List<PlanoUnidad> plano(boolean finanzas, LocalDate hoy) {
        return db.sql("""
                SELECT u.id, u.numero, u.piso, c.id, c.nombre, b.id, b.nombre, b.nro_pisos,
                       (LOWER(b.nombre) LIKE 'sótano%' OR NOT EXISTS (
                           SELECT 1 FROM unidad arriba WHERE arriba.id_bloque = b.id AND COALESCE(arriba.piso, 1) > 0
                       )),
                       u.precio, u.estado_limpieza,
                """ + ESTADO + """
                       , CASE WHEN EXISTS (
                           SELECT 1 FROM unidad_persona v
                           WHERE v.id_unidad = u.id AND v.id_persona = contacto.id AND v.reside = 1 AND v.fecha_fin IS NULL
                       ) THEN CONCAT_WS(' ', contacto.nombres, contacto.apellidos) END,
                       CASE WHEN :finanzas THEN COALESCE(r.saldo, 0) END,
                       CASE WHEN :finanzas THEN COALESCE(r.cantidad, 0) END,
                       :finanzas AND COALESCE(r.vencida, FALSE),
                       contacto.telefono,
                       (SELECT COUNT(*) FROM incidencia i WHERE i.id_unidad = u.id AND i.estado < 3),
                       u.tipo, u.proyectada, NULLIF(CONCAT_WS(' ', contacto.nombres, contacto.apellidos), '')
                FROM unidad u JOIN bloque b ON b.id = u.id_bloque
                JOIN condominio c ON c.id = b.id_condominio
                LEFT JOIN persona contacto ON contacto.id = (
                    SELECT v.id_persona FROM unidad_persona v
                    WHERE v.id_unidad = u.id AND v.fecha_fin IS NULL AND (v.reside = 1 OR v.rol = 'PROPIETARIO')
                    ORDER BY v.reside DESC, v.responsable_pago DESC, v.fecha_inicio DESC, v.id DESC LIMIT 1
                )
                LEFT JOIN (
                    SELECT id_unidad, COUNT(*) AS cantidad, SUM(saldo) AS saldo,
                           MAX(saldo > 0 AND fecha_vencimiento < :hoy) AS vencida
                    FROM recibo WHERE :finanzas GROUP BY id_unidad
                ) r ON r.id_unidad = u.id
                ORDER BY c.nombre, c.id, b.nombre, b.id, u.piso DESC, u.numero
                """).param("finanzas", finanzas).param("hoy", hoy)
                .query((rs, i) -> new PlanoUnidad(rs.getLong(1), rs.getString(2), rs.getObject(3, Integer.class),
                        rs.getLong(4), rs.getString(5), rs.getLong(6), rs.getString(7),
                        rs.getObject(8, Integer.class), rs.getBoolean(9), rs.getBigDecimal(10),
                        rs.getInt(11), rs.getInt(12), rs.getString(13), rs.getBigDecimal(14),
                        rs.getObject(15, Integer.class), rs.getBoolean(16), rs.getString(17),
                        rs.getInt(18), rs.getString(19), rs.getBoolean(20), rs.getString(21))).list();
    }

    public List<CuartoLimpieza> cuartosLimpieza() {
        return db.sql("""
                SELECT u.id, u.numero, CONCAT_WS(' · ', c.nombre, b.nombre), u.estado_limpieza, c.id, c.nombre
                FROM unidad u JOIN bloque b ON b.id = u.id_bloque JOIN condominio c ON c.id = b.id_condominio
                ORDER BY c.nombre, b.nombre, u.numero
                """).query((rs, i) -> new CuartoLimpieza(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getInt(4), rs.getLong(5), rs.getString(6))).list();
    }

    public Optional<Long> bloquearUnidad(long id) {
        return db.sql("SELECT id FROM unidad WHERE id = :id FOR UPDATE").param("id", id).query(Long.class).optional();
    }

    public Integer disponibilidad(long id) {
        return db.sql("SELECT " + ESTADO + " FROM unidad u WHERE u.id = :id")
                .param("id", id).query(Integer.class).single();
    }

    public void limpiar(long id, int estado) {
        db.sql("UPDATE unidad SET estado_limpieza = :estado WHERE id = :id")
                .param("estado", estado).param("id", id).update();
    }

    public void limpiarLote(List<Long> unidades, int estado) {
        db.sql("UPDATE unidad SET estado_limpieza = :estado WHERE id IN (:ids)")
                .param("estado", estado).param("ids", unidades).update();
    }
}
