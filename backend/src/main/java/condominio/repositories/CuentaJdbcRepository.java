package condominio.repositories;

import condominio.dto.AccesoDto.*;
import condominio.entities.CodigosEstado;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class CuentaJdbcRepository {
    private static final String DATOS_USUARIO = """
            SELECT u.id, COALESCE(NULLIF(CONCAT_WS(' ', p.nombres, p.apellidos), ''), u.nombre),
                   u.correo, u.rol, p.tipo_documento, p.nro_documento, p.telefono, u.estado,
                   u.version_sesion, u.ultimo_acceso
            FROM usuario u LEFT JOIN persona p ON p.id = u.id_persona
            """;

    private final JdbcClient db;

    public CuentaJdbcRepository(JdbcClient db) {
        this.db = db;
    }

    public Optional<Long> personaDeEmpleado(long empleado) {
        return db.sql("""
                SELECT p.id FROM empleado e JOIN persona p ON p.id = e.id_persona
                WHERE e.id = :empleado AND e.estado = 1 FOR UPDATE OF p
                """).param("empleado", empleado).query(Long.class).optional();
    }

    public void actualizarCorreoPersona(long persona, String correo) {
        db.sql("UPDATE persona SET correo = :correo WHERE id = :id")
                .param("correo", correo).param("id", persona).update();
    }

    public Optional<String> bloquearRol(String rol) {
        return db.sql("SELECT codigo FROM rol WHERE codigo = :rol FOR UPDATE").param("rol", rol)
                .query(String.class).optional();
    }

    public Optional<Long> personaPorCorreoBloqueada(String correo) {
        return db.sql("SELECT id FROM persona WHERE correo = :correo FOR UPDATE")
                .param("correo", correo).query(Long.class).optional();
    }

    public Optional<PersonaRegistrada> fichaPorDocumentoBloqueada(String tipo, String documento) {
        return db.sql("""
                SELECT id, correo FROM persona WHERE tipo_documento = :tipo AND nro_documento = :documento
                FOR UPDATE
                """).param("tipo", tipo).param("documento", documento)
                .query((rs, i) -> new PersonaRegistrada(rs.getLong(1), rs.getString(2))).optional();
    }

    public long crearFicha(Registro registro, String documento, String correo) {
        var generada = new GeneratedKeyHolder();
        db.sql("""
                INSERT INTO persona(nombres, apellidos, tipo_documento, nro_documento, telefono, correo)
                VALUES (:nombre, :apellidos, :tipo, :documento, :telefono, :correo)
                """).param("nombre", registro.nombre()).param("apellidos", registro.apellidos())
                .param("tipo", registro.tipoDocumento()).param("documento", documento)
                .param("telefono", registro.telefono()).param("correo", correo).update(generada, "id");
        return generada.getKey().longValue();
    }

    public Optional<Credencial> credencial(String correo) {
        return db.sql("SELECT id, clave_hash, version_sesion, estado FROM usuario WHERE correo = :correo")
                .param("correo", correo).query((rs, i) -> new Credencial(rs.getLong(1), rs.getString(2),
                        rs.getLong(3), CodigosEstado.etiqueta(CodigosEstado.CUENTA, rs.getByte(4)))).optional();
    }

    public Optional<Usuario> usuario(long id) {
        return db.sql(DATOS_USUARIO + "WHERE u.id = :id").param("id", id)
                .query((rs, i) -> new Usuario(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7), CodigosEstado.etiqueta(CodigosEstado.CUENTA, rs.getByte(8)), rs.getLong(9),
                        rs.getObject(10, java.time.LocalDateTime.class))).optional();
    }

    public List<Rol> roles() {
        return db.sql("SELECT id_rol, codigo, nombre, descripcion FROM rol ORDER BY id_rol")
                .query((rs, i) -> new Rol(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4))).list();
    }

    public Optional<Rol> rol(String codigo) {
        return db.sql("SELECT id_rol, codigo, nombre, descripcion FROM rol WHERE codigo = :codigo")
                .param("codigo", codigo).query((rs, i) -> new Rol(rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getString(4))).optional();
    }

    public List<Usuario> usuarios() {
        return db.sql(DATOS_USUARIO + "ORDER BY (u.estado <> 1), u.creado DESC, u.id DESC")
                .query((rs, i) -> new Usuario(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7), CodigosEstado.etiqueta(CodigosEstado.CUENTA, rs.getByte(8)), rs.getLong(9),
                        rs.getObject(10, java.time.LocalDateTime.class))).list();
    }

    public void convertirEnAdmin(long id, String rol) {
        db.sql("UPDATE usuario SET rol = :rol, id_persona = NULL, version_sesion = version_sesion + 1 WHERE id = :id")
                    .param("rol", rol).param("id", id).update();
    }

    public int vincularPersona(long id, String rol, long persona, String correo) {
        return db.sql("UPDATE usuario SET rol = :rol, id_persona = :persona, version_sesion = version_sesion + 1 WHERE id = :id AND correo = :correo")
                    .param("rol", rol).param("persona", persona).param("id", id).param("correo", correo).update();
    }

    public void actualizarRol(long id, String rol) {
        db.sql("UPDATE usuario SET rol = :rol, version_sesion = version_sesion + 1 WHERE id = :id")
                    .param("rol", rol).param("id", id).update();
    }

    public void registrarEntrada(long id) {
        db.sql("UPDATE usuario SET ultimo_acceso = CURRENT_TIMESTAMP WHERE id = :id")
                .param("id", id).update();
    }

    public Optional<Long> bloquearPersonaDeCuenta(long id) {
        return db.sql("""
                SELECT p.id FROM usuario u JOIN persona p ON p.id = u.id_persona
                WHERE u.id = :id FOR UPDATE OF p
                """).param("id", id).query(Long.class).optional();
    }

    public Optional<PerfilCuenta> bloquearCuentaActiva(long id) {
        return db.sql("SELECT clave_hash, id_persona FROM usuario WHERE id = :id AND estado = 2 FOR UPDATE")
                .param("id", id).query((rs, i) -> new PerfilCuenta(rs.getString(1), rs.getObject(2, Long.class))).optional();
    }

    public void actualizarCorreoCuenta(long id, String correo) {
        db.sql("UPDATE usuario SET correo = :correo WHERE id = :id")
                    .param("correo", correo).param("id", id).update();
    }

    public int actualizarClave(long id, String hash) {
        return db.sql("UPDATE usuario SET clave_hash = :hash, version_sesion = version_sesion + 1 WHERE id = :id")
                    .param("hash", hash).param("id", id).update();
    }

    public void actualizarEstado(long id, byte estado) {
        db.sql("UPDATE usuario SET estado = :estado, version_sesion = version_sesion + 1 WHERE id = :id")
                .param("estado", estado).param("id", id).update();
    }

    public long contarAdministradores() {
        return db.sql("SELECT COUNT(*) FROM usuario WHERE rol = 'ADMIN' AND estado = 2").query(Long.class).single();
    }

    public record PersonaRegistrada(long id, String correo) {}
    public record PerfilCuenta(String hash, Long persona) {}
    public record Credencial(long id, String hash, long version, String estado) {}
}
