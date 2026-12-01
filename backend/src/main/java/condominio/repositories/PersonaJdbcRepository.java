package condominio.repositories;


import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PersonaJdbcRepository {
    private final JdbcClient db;

    public PersonaJdbcRepository(JdbcClient db) {
        this.db = db;
    }

    public String correoBloqueado(long id) {
        return (String) db.sql("SELECT correo FROM persona WHERE id = :id FOR UPDATE")
                .param("id", id).query().singleRow().get("correo");
    }

    public boolean cuentaBloqueada(long id) {
        return db.sql("SELECT id FROM usuario WHERE id_persona = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    public boolean tieneCuenta(long id) {
        return db.sql("SELECT EXISTS (SELECT 1 FROM usuario WHERE id_persona = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    public boolean tieneVinculos(long id) {
        return db.sql("SELECT EXISTS (SELECT 1 FROM unidad_persona WHERE id_persona = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    public boolean esEmpleado(long id) {
        return db.sql("SELECT EXISTS (SELECT 1 FROM empleado WHERE id_persona = :id)")
                .param("id", id).query(Boolean.class).single();
    }

    public boolean tieneMovimientos(long id) {
        return db.sql("""
                SELECT EXISTS (SELECT 1 FROM recibo WHERE id_responsable = :id)
                    OR EXISTS (SELECT 1 FROM pago WHERE id_persona = :id)
                """).param("id", id).query(Boolean.class).single();
    }
}
