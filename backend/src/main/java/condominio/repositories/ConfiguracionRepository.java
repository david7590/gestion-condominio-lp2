package condominio.repositories;


import condominio.dto.ConfiguracionDto.Cobranza;
import condominio.dto.ConfiguracionDto.Contacto;
import condominio.exception.RecursoNoEncontradoException;
import java.sql.Types;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ConfiguracionRepository {
    private final JdbcClient db;

    public ConfiguracionRepository(JdbcClient db) {
        this.db = db;
    }

    public Cobranza cobranza(long id) {
        return db.sql("""
                SELECT dia_emision, dias_gracia, tasa_mora, emision_automatica
                FROM condominio WHERE id = :id
                """).param("id", id)
                .query((r, n) -> new Cobranza(r.getInt(1), r.getInt(2), r.getBigDecimal(3), r.getBoolean(4)))
                .optional().orElseThrow(() -> new RecursoNoEncontradoException("El condominio no existe"));
    }

    public void guardarCobranza(long id, Cobranza regla) {
        db.sql("""
                UPDATE condominio SET dia_emision = :dia, dias_gracia = :gracia, tasa_mora = :tasa,
                       emision_automatica = :automatica WHERE id = :id
                """).param("id", id).param("dia", regla.diaEmision()).param("gracia", regla.diasGracia())
                .param("tasa", regla.tasaMora()).param("automatica", regla.emisionAutomatica()).update();
    }

    public List<Map<String, Object>> plantillas() {
        return db.sql("SELECT codigo, texto FROM plantilla_whatsapp ORDER BY codigo").query()
                .listOfRows();
    }

    public void guardarPlantilla(String codigo, String texto) {
        db.sql("""
                    INSERT INTO plantilla_whatsapp(codigo,texto) VALUES (:codigo,:texto) AS nueva
                    ON DUPLICATE KEY UPDATE texto = nueva.texto
                    """).param("codigo", codigo).param("texto", texto.strip()).update();
    }

    public List<Contacto> contactos(Long condominio) {
        return db.sql("""
                SELECT DISTINCT p.id, CONCAT_WS(' ', p.nombres, p.apellidos), p.telefono, v.rol
                FROM persona p JOIN unidad_persona v ON p.id = v.id_persona
                JOIN unidad u ON u.id = v.id_unidad JOIN bloque b ON b.id = u.id_bloque
                WHERE v.fecha_fin IS NULL AND (v.rol = 'PROPIETARIO' OR v.reside = 1)
                    AND p.telefono IS NOT NULL AND (:condominio IS NULL OR b.id_condominio = :condominio)
                ORDER BY 2, 4
                """).param("condominio", condominio, Types.BIGINT)
                .query((r, n) -> new Contacto(r.getLong(1), r.getString(2), r.getString(3), r.getString(4))).list();
    }
}
