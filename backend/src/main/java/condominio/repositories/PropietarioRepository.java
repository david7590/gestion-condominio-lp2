package condominio.repositories;

import java.util.List;
import condominio.dto.PropietarioDto.*;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PropietarioRepository {
    private final JdbcClient db;

    public PropietarioRepository(JdbcClient db) {
        this.db = db;
    }

    private static final String AMBITO = """
            JOIN usuario cuenta ON cuenta.id = :cuenta AND cuenta.id_persona = r.id_responsable
            WHERE EXISTS (
                SELECT 1 FROM unidad_persona v WHERE v.id_unidad = u.id
                AND v.id_persona = cuenta.id_persona AND (v.rol = 'PROPIETARIO' OR (cuenta.rol = 'RESIDENTE' AND v.reside = 1)) AND v.fecha_fin IS NULL
            )
            """;

    public List<ReciboPropio> recibos(long usuario) {
        return db.sql("""
                SELECT r.id, r.nro_recibo AS nroRecibo, u.id AS idUnidad, u.numero AS unidad, b.id_condominio AS idCondominio,
                       r.fecha_vencimiento AS fechaVencimiento, r.total, r.saldo,
                       CASE WHEN r.estado = 5 THEN 'CANCELADA' WHEN r.saldo = 0 THEN 'PAGADO'
                            WHEN r.fecha_vencimiento < CURRENT_DATE THEN 'VENCIDO'
                            WHEN r.monto_pagado > 0 THEN 'PARCIAL' ELSE 'PENDIENTE' END AS estado
                FROM recibo r JOIN unidad u ON u.id = r.id_unidad JOIN bloque b ON b.id = u.id_bloque
                """ + AMBITO + " ORDER BY r.fecha_vencimiento DESC, r.id DESC")
                .param("cuenta", usuario).query(ReciboPropio.class).list();
    }

    public List<PagoPropio> pagos(long usuario) {
        return db.sql("""
                SELECT p.id, r.nro_recibo AS recibo, p.fecha_pago AS fechaPago, p.monto, p.metodo_pago AS metodoPago,
                       b.id_condominio AS idCondominio,
                       ELT(p.estado, 'EN_REVISION', 'VALIDADO', 'RECHAZADO') AS estado
                FROM pago p JOIN recibo r ON r.id = p.id_recibo JOIN unidad u ON u.id = r.id_unidad
                JOIN bloque b ON b.id = u.id_bloque
                """ + AMBITO + """
                AND (p.id_persona IS NULL OR p.id_persona = cuenta.id_persona)
                ORDER BY p.fecha_pago DESC, p.id DESC
                """).param("cuenta", usuario).query(PagoPropio.class).list();
    }

    public Optional<Long> personaResponsable(long usuario, long recibo) {
        return db.sql("""
                SELECT cuenta.id_persona FROM recibo r JOIN unidad u ON u.id = r.id_unidad
                """ + AMBITO + " AND r.id = :id FOR UPDATE OF r")
                .param("cuenta", usuario).param("id", recibo)
                .query(Long.class).optional();
    }

    public Optional<Long> pagoPropio(long usuario, long id) {
        return db.sql("""
                SELECT p.id FROM pago p JOIN recibo r ON r.id = p.id_recibo JOIN unidad u ON u.id = r.id_unidad
                """ + AMBITO + " AND p.id = :id AND p.id_persona = cuenta.id_persona FOR UPDATE OF p")
                .param("cuenta", usuario).param("id", id).query(Long.class).optional();
    }

    public List<IncidenciaPropia> incidencias(long usuario) {
        return db.sql("""
                SELECT i.id, i.id_condominio AS idCondominio, i.titulo, i.ubicacion, i.prioridad, i.estado,
                       i.registrada, i.cerrada
                FROM incidencia i JOIN usuario cuenta ON cuenta.id = :cuenta AND cuenta.id_persona = i.id_reportante
                WHERE EXISTS (SELECT 1 FROM unidad_persona v WHERE v.id_unidad = i.id_unidad
                    AND v.id_persona = cuenta.id_persona AND (v.rol = 'PROPIETARIO' OR (cuenta.rol = 'RESIDENTE' AND v.reside = 1)) AND v.fecha_fin IS NULL)
                ORDER BY i.registrada DESC, i.id DESC
                """).param("cuenta", usuario).query(IncidenciaPropia.class).list();
    }

    public Optional<Vinculo> vinculo(long usuario, long unidad) {
        return db.sql("""
                SELECT cuenta.id_persona, b.id_condominio, CONCAT(b.nombre, ' · ', u.numero)
                FROM unidad u JOIN bloque b ON b.id = u.id_bloque
                JOIN unidad_persona v ON v.id_unidad = u.id
                JOIN usuario cuenta ON cuenta.id = :cuenta AND cuenta.id_persona = v.id_persona
                WHERE u.id = :id AND (v.rol = 'PROPIETARIO' OR (cuenta.rol = 'RESIDENTE' AND v.reside = 1)) AND v.fecha_fin IS NULL FOR UPDATE OF v
                """).param("cuenta", usuario).param("id", unidad)
                .query((rs, i) -> new Vinculo(rs.getLong(1), rs.getLong(2), rs.getString(3)))
                .optional();
    }

    public void registrarReportante(long persona, long id) {
        db.sql("UPDATE incidencia SET id_reportante = :persona WHERE id = :id")
                .param("persona", persona).param("id", id).update();
    }

    public record Vinculo(long persona, long condominio, String ubicacion) {}
}
