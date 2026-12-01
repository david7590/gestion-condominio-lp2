package condominio.repositories;

import condominio.dto.TipoDocumentoDto.Tipo;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class TipoDocumentoRepository {
    private final JdbcClient db;

    public TipoDocumentoRepository(JdbcClient db) {
        this.db = db;
    }

    public List<Tipo> activos() {
        return db.sql("""
                SELECT codigo, nombre, indicacion, solo_digitos, patron FROM tipo_documento
                WHERE estado = 1 ORDER BY id_tipo_documento
                """).query((rs, i) -> new Tipo(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getBoolean(4), rs.getString(5))).list();
    }

    public Optional<String> documentoValido(String tipo, String documento) {
        return db.sql("""
                SELECT codigo FROM tipo_documento
                WHERE codigo = :tipo AND estado = 1
                  AND REGEXP_LIKE(:documento, patron, 'c')
                """).param("tipo", tipo).param("documento", documento).query(String.class).optional();
    }
}
