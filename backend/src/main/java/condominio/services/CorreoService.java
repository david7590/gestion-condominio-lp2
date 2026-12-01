package condominio.services;

import condominio.dto.SmtpDto;

import condominio.dto.CorreoDto.*;
import condominio.services.CorreoSmtp;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import condominio.repositories.CorreoRepository;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;

@org.springframework.stereotype.Service

public class CorreoService {
    private static final Logger LOG = LoggerFactory.getLogger(CorreoService.class);

    private final CorreoRepository registros;
    private final CorreoSmtp correo;

    public CorreoService(CorreoRepository registros, CorreoSmtp correo) {
        this.registros = registros;
        this.correo = correo;
    }

    public SmtpDto.Estado configuracion() { return correo.consultar(); }

    public SmtpDto.Estado configurar(Credenciales datos) {
        return correo.configurarGmail(datos.remitente(), datos.claveAplicacion(), datos.host(), datos.puerto());
    }

    public List<Pendiente> pendientes() {
        return registros.pendientes(null);
    }

    public List<Resultado> enviar(Solicitud solicitud) {
        var conexion = correo.paraEnvio();
        return solicitud.recibos().stream().distinct().map(id -> enviarRecibo(id, conexion)).toList();
    }

    private Resultado enviarRecibo(long id, CorreoSmtp.Conexion conexion) {
        var filas = registros.pendientes(id);
        if (filas.isEmpty()) return new Resultado(id, false, "El recibo ya no tiene saldo o no existe");
        var r = filas.getFirst();
        try {
            if (r.correo() == null) return new Resultado(id, false, "El responsable no tiene correo");
            var destinatario = new InternetAddress(r.correo(), true);
            destinatario.validate();
            var mensaje = new SimpleMailMessage();
            mensaje.setFrom(conexion.remitente());
            mensaje.setTo(destinatario.getAddress());
            mensaje.setSubject("Recordatorio de pago · Recibo " + r.nroRecibo());
            mensaje.setText(String.format(new Locale.Builder().setLanguage("es").setRegion("PE").build(),
                    "Hola, %s.%n%nEl recibo %s de la unidad %s (%s, %s) tiene un saldo de S/ %.2f. "
                    + "Vence el %s.%n%nSi ya pagaste, comunícate con la administración para verificar el abono.%n",
                    r.responsable(), r.nroRecibo(), r.unidad(), r.bloque(), r.condominio(), r.saldo(), r.vencimiento()));
            conexion.sender().send(mensaje);
            return new Resultado(id, true, "Enviado");
        } catch (AddressException ex) {
            return new Resultado(id, false, "Correo del responsable inválido");
        } catch (MailException ex) {
            LOG.warn("SMTP rechazó el recordatorio del recibo {} ({})", id, ex.getClass().getSimpleName());
            return new Resultado(id, false, "Falló el envío SMTP");
        }
    }


}
