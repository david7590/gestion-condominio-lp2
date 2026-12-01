package condominio.repositories;


import condominio.dto.CorreoDto.Pendiente;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CorreoRepository {
    private final JdbcClient db;

    public CorreoRepository(JdbcClient db) {
        this.db = db;
    }

    private static final String PENDIENTES = """
            SELECT r.id, c.id, c.nombre, b.id, b.nombre, u.numero,
                   CONCAT_WS(' ', p.nombres, p.apellidos), p.correo, r.nro_recibo, r.fecha_vencimiento, r.saldo,
                   CASE WHEN r.fecha_vencimiento < :hoy THEN 'Vencido' ELSE 'Por vencer' END,
                   u.id, p.telefono
            FROM recibo r JOIN unidad u ON u.id = r.id_unidad
            JOIN bloque b ON b.id = u.id_bloque JOIN condominio c ON c.id = b.id_condominio
            LEFT JOIN persona p ON p.id = r.id_responsable
            WHERE r.saldo > 0
            """;

    public List<Pendiente> pendientes(Long id) {
        var consulta = db.sql(PENDIENTES + (id == null ? " ORDER BY r.fecha_vencimiento, r.id" : " AND r.id = :id")).param("hoy", LocalDate.now(ZoneId.of("America/Lima")));
        if (id != null) consulta.param("id", id);
        return consulta.query((rs, i) -> new Pendiente(rs.getLong(1), rs.getLong(2), rs.getString(3), rs.getLong(4),
                rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9),
                rs.getObject(10, LocalDate.class), rs.getBigDecimal(11), rs.getString(12), rs.getLong(13), rs.getString(14))).list();
    }
}
