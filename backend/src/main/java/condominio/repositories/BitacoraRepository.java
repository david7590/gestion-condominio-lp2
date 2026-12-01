package condominio.repositories;

import condominio.dto.BitacoraDto.Evento;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class BitacoraRepository {
    private final JdbcClient db;

    public BitacoraRepository(JdbcClient db) {
        this.db = db;
    }

    public List<Evento> listar() {
        return db.sql("""
                SELECT id, fecha, id_usuario AS idUsuario, actor, accion, metodo, ruta, entidad, id_registro AS idRegistro,
                       estado_http AS estadoHttp, cambios
                FROM bitacora ORDER BY fecha DESC, id DESC LIMIT 500
                """).query(Evento.class).list();
    }

    public void registrar(long usuario, String actor, String operacion, String metodo, String ruta, String entidad, Long id, int estado, String cambios) {
        db.sql("""
                INSERT INTO bitacora(id_usuario, actor, accion, metodo, ruta, entidad, id_registro, estado_http, cambios)
                VALUES (:usuario, :actor, :accion, :metodo, :ruta, :entidad, :registro, :estado, CAST(:cambios AS JSON))
                """).param("usuario", usuario).param("actor", actor)
                .param("accion", operacion).param("metodo", metodo).param("ruta", ruta)
                .param("entidad", entidad).param("registro", id, java.sql.Types.BIGINT)
                .param("estado", estado).param("cambios", cambios).update();
    }
}
