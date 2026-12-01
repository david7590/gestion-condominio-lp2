package condominio.services;

import condominio.dto.SmtpDto.*;
import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CorreoSmtp {
    private volatile Conexion conexion;

    public CorreoSmtp(JavaMailSender sender, @Value("${spring.mail.username:}") String usuario,
            @Value("${spring.mail.password:}") String clave, @Value("${spring.mail.host}") String host,
            @Value("${spring.mail.port}") int puerto) {
        conexion = new Conexion(sender, usuario, host, puerto, !usuario.isBlank() && !clave.isBlank(), false);
    }

    public Estado consultar() {
        var actual = conexion;
        return new Estado(actual.remitente(), actual.host(), actual.puerto(), actual.configurada(), actual.temporal());
    }

    public Estado configurarGmail(String usuario, String clave, String host, Integer puerto) {
        if (host != null && !"smtp.gmail.com".equalsIgnoreCase(host)) {
            throw new IllegalArgumentException("La prueba con contraseña de aplicación usa smtp.gmail.com");
        }
        int puertoGmail = puerto == null ? 587 : puerto;
        if (puertoGmail != 465 && puertoGmail != 587) {
            throw new IllegalArgumentException("Selecciona el puerto Gmail 587 (STARTTLS) o 465 (TLS)");
        }
        var sender = new JavaMailSenderImpl();
        sender.setHost("smtp.gmail.com");
        sender.setPort(puertoGmail);
        sender.setUsername(usuario.strip());
        String claveNormalizada = clave.replace(" ", "");
        if (claveNormalizada.length() != 16) {
            throw new IllegalArgumentException("La contraseña de aplicación de Google debe tener 16 caracteres");
        }
        sender.setPassword(claveNormalizada);
        sender.setDefaultEncoding("UTF-8");
        var opciones = new Properties();
        opciones.setProperty("mail.smtp.auth", "true");
        opciones.setProperty("mail.smtp.starttls.enable", Boolean.toString(puertoGmail == 587));
        opciones.setProperty("mail.smtp.starttls.required", Boolean.toString(puertoGmail == 587));
        opciones.setProperty("mail.smtp.ssl.enable", Boolean.toString(puertoGmail == 465));
        opciones.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        opciones.setProperty("mail.smtp.connectiontimeout", "5000");
        opciones.setProperty("mail.smtp.timeout", "8000");
        opciones.setProperty("mail.smtp.writetimeout", "8000");
        sender.setJavaMailProperties(opciones);
        try {
            sender.testConnection();
        } catch (jakarta.mail.MessagingException ex) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Gmail no aceptó la conexión. Revisa el acceso a Internet y la contraseña de aplicación");
        }
        conexion = new Conexion(sender, sender.getUsername(), sender.getHost(), sender.getPort(), true, true);
        return consultar();
    }

    public Conexion paraEnvio() {
        var actual = conexion;
        if (!actual.configurada()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Configura el correo en Configuración o define SMTP_USER y SMTP_APP_PASSWORD");
        }
        return actual;
    }

    public record Conexion(JavaMailSender sender, String remitente, String host, int puerto,
                           boolean configurada, boolean temporal) {}
}
