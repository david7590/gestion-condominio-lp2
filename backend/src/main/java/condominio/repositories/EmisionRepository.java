package condominio.repositories;

import condominio.entities.CodigosEstado;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EmisionRepository {
    private final JdbcClient db;

    public EmisionRepository(JdbcClient db) {
        this.db = db;
    }

    private static final byte ABIERTO = new CodigosEstado.Periodo().convertToDatabaseColumn("ABIERTO");

    public List<Long> pendientes(LocalDate hoy) {
        return db.sql("""
                SELECT p.id FROM periodo p JOIN condominio c ON c.id = p.id_condominio
                WHERE c.emision_automatica AND c.dia_emision <= :dia
                    AND p.anio = :anio AND p.mes = :mes AND p.estado = :abierto
                    AND EXISTS (SELECT 1 FROM gasto g WHERE g.id_periodo = p.id)
                """).param("dia", hoy.getDayOfMonth()).param("anio", hoy.getYear())
                .param("mes", hoy.getMonthValue()).param("abierto", ABIERTO).query(Long.class).list();
    }
}
