package condominio.services;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;

@org.springframework.stereotype.Service
public class RespaldoService {
    private final DataSource dataSource;
    private final String clave;
    private final String ejecutable;

    public RespaldoService(DataSource dataSource,
            @Value("${spring.datasource.password:}") String clave,
            @Value("${MYSQLDUMP_PATH:}") String ejecutable) {
        this.dataSource = dataSource;
        this.clave = clave;
        this.ejecutable = ejecutable;
    }

    public Respaldo respaldo() throws Exception {
        Path temporal = Files.createTempFile("condominios-", ".sql");
        boolean listo = false;
        try {
            URI url;
            String usuario;
            try (var conexion = dataSource.getConnection()) {
                var metadatos = conexion.getMetaData();
                url = URI.create(metadatos.getURL().substring("jdbc:".length()));
                usuario = metadatos.getUserName().split("@", 2)[0];
            }
            String esquema = url.getPath().substring(1);
            if (!esquema.matches("[A-Za-z0-9_]+")) throw new IllegalStateException("Nombre de base de datos inválido");
            var proceso = new ProcessBuilder(List.of(binario(), "--single-transaction", "--quick", "--no-tablespaces",
                    "--skip-lock-tables", "--set-gtid-purged=OFF", "--default-character-set=utf8mb4",
                    "--host=" + url.getHost(), "--port=" + (url.getPort() == -1 ? 3306 : url.getPort()),
                    "--user=" + usuario, "--result-file=" + temporal, "--databases", esquema));
            proceso.environment().put("MYSQL_PWD", clave);
            proceso.redirectError(ProcessBuilder.Redirect.DISCARD);
            proceso.redirectOutput(ProcessBuilder.Redirect.DISCARD);
            var dump = proceso.start();
            try {
                if (!dump.waitFor(120, TimeUnit.SECONDS) || dump.exitValue() != 0 || Files.size(temporal) == 0) {
                    throw new IOException("mysqldump no terminó correctamente");
                }
            } finally {
                if (dump.isAlive()) dump.destroyForcibly();
            }
            String nombre = "condominios-" + LocalDate.now(ZoneId.of("America/Lima")) + ".sql";
            long bytes = Files.size(temporal);
            var entrada = Files.newInputStream(temporal, java.nio.file.StandardOpenOption.DELETE_ON_CLOSE);
            listo = true;
            return new Respaldo(nombre, bytes, entrada);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo generar el respaldo. Revisa MYSQLDUMP_PATH y los permisos de MySQL");
        } finally {
            if (!listo) Files.deleteIfExists(temporal);
        }
    }

    public record Respaldo(String nombre, long bytes, java.io.InputStream entrada) {}

    private String binario() {
        if (!ejecutable.isBlank()) return ejecutable;
        var archivos = System.getenv("ProgramFiles");
        if (archivos != null) {
            Path mysql = Path.of(archivos, "MySQL", "MySQL Server 8.0", "bin", "mysqldump.exe");
            if (Files.isRegularFile(mysql)) return mysql.toString();
        }
        return "mysqldump";
    }
}
