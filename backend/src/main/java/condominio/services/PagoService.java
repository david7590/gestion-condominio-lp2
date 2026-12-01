package condominio.services;

import condominio.exception.RecursoNoEncontradoException;
import condominio.entities.Pago;
import condominio.entities.Cuota;
import condominio.repositories.PagoRepository;
import condominio.repositories.PersonaRepository;
import condominio.repositories.ReciboRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.multipart.MultipartFile;

/** Confirma pagos administrativos y gestiona los comprobantes remitidos por residentes. */
@Service
public class PagoService extends CrudService<Pago> {

    private static final Set<String> EXTENSIONES = Set.of("jpg", "jpeg", "png", "pdf");

    private final PagoRepository pagoRepo;
    private final ReciboRepository reciboRepo;
    private final PersonaRepository personaRepo;
    private final ReciboService reciboService;
    private final Path carpeta;
    private final MorosidadService morosidad;

    public PagoService(PagoRepository repo, ReciboRepository reciboRepo, PersonaRepository personaRepo,
                       ReciboService reciboService, MorosidadService morosidad,
                       @Value("${app.comprobantes-dir:uploads/comprobantes}") String carpeta) {
        super(repo, "Pago");
        this.pagoRepo = repo;
        this.reciboRepo = reciboRepo;
        this.personaRepo = personaRepo;
        this.reciboService = reciboService;
        this.morosidad = morosidad;
        this.carpeta = Path.of(carpeta).toAbsolutePath();
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Pago guardar(Pago pago) {
        if (pago.getId() != null) {
            var recibo = bloquearCuotaDePago(pago.getId());
            if (pago.getRecibo() == null || !recibo.getId().equals(pago.getRecibo().getId())) {
                throw new IllegalArgumentException("El recibo de un pago en revisión debe conservarse");
            }
            bloquearPago(pago.getId());
            return super.guardar(pago);
        }
        return registrar(pago, true);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Pago solicitar(Pago pago) {
        return registrar(pago, false);
    }

    private Pago registrar(Pago pago, boolean confirmar) {
        if (pago.getRecibo() == null || pago.getRecibo().getId() == null) {
            throw new IllegalArgumentException("Debe seleccionar un recibo");
        }
        var recibo = reciboRepo.findLockedById(pago.getRecibo().getId()).orElseThrow(() ->
                new RecursoNoEncontradoException("El recibo no existe"));
        if ("PAGADO".equals(recibo.getEstado()) || "CANCELADA".equals(recibo.getEstado())) {
            throw new IllegalStateException("La cuota ya está pagada o cancelada");
        }
        reciboService.recalcular(recibo);
        if (recibo.getMontoPagado().signum() > 0 || "PAGADO".equals(recibo.getEstado())
                || pagoRepo.suma(recibo.getId(), "EN_REVISION", null).signum() > 0) {
            throw new IllegalStateException("La cuota ya tiene un pago o un abono en revisión");
        }
        if (pago.getMonto() == null || pago.getMonto().compareTo(recibo.getTotal()) != 0) {
            throw new IllegalArgumentException("El monto debe coincidir con el total de la cuota: S/ " + recibo.getTotal());
        }
        pago.setRecibo(recibo);
        pago.setPersona(referencia(personaRepo, pago.getPersona(), "persona", false));
        pago.setEstado(confirmar ? "VALIDADO" : "EN_REVISION");
        pago.setComprobante(null);
        pago.setFechaValidacion(confirmar ? LocalDateTime.now().withNano(0) : null);
        var guardado = pagoRepo.saveAndFlush(pago);
        if (confirmar) {
            recibo.setFechaPago(guardado.getFechaPago().toLocalDate());
            reciboService.recalcular(recibo);
            morosidad.actualizar(recibo.getUnidad().getId());
        }
        return guardado;
    }

    @Override
    protected void preparar(Pago e, Pago anterior) {
        e.setRecibo(referencia(reciboRepo, e.getRecibo(), "recibo", true));
        e.setPersona(referencia(personaRepo, e.getPersona(), "persona", false));

        exigirEnRevision(anterior);
        e.setEstado(anterior.getEstado());
        e.setComprobante(anterior.getComprobante());
        e.setFechaValidacion(anterior.getFechaValidacion());

        Cuota r = reciboService.recalcular(e.getRecibo());
        if ("PAGADO".equals(r.getEstado()) || "CANCELADA".equals(r.getEstado())) {
            throw new IllegalStateException("La cuota ya está pagada o cancelada");
        }
        if (pagoRepo.suma(r.getId(), "EN_REVISION", e.getId()).signum() > 0) {
            throw new IllegalStateException("La cuota ya tiene otro abono en revisión");
        }
        if (e.getMonto().compareTo(r.getSaldo()) != 0) {
            throw new IllegalArgumentException("El monto debe coincidir con el saldo de la cuota: S/ " + r.getSaldo());
        }
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        bloquearPago(id);
        super.eliminar(id);
    }

    @Override
    protected void antesDeEliminar(Pago e) {
        if ("VALIDADO".equals(e.getEstado())) {
            throw new IllegalStateException("Un pago VALIDADO no se puede eliminar");
        }
        borrarArchivo(e.getComprobante());
    }

    /** La administración aprueba el pago: pasa a VALIDADO y se descuenta del saldo del recibo. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Pago validar(Long id) {
        var cuota = bloquearCuotaDePago(id);
        Pago p = bloquearPago(id);
        exigirEnRevision(p);
        if ("PAGADO".equals(cuota.getEstado()) || "CANCELADA".equals(cuota.getEstado())) {
            throw new IllegalStateException("La cuota ya está pagada o cancelada");
        }
        Cuota r = reciboService.recalcular(cuota);
        if (p.getMonto().compareTo(r.getSaldo()) != 0) {
            throw new IllegalArgumentException("El pago (S/ " + p.getMonto() + ") no coincide con el saldo actual del recibo (S/ "
                    + r.getSaldo() + "); rechácelo o corrija el monto");
        }
        p.setEstado("VALIDADO");
        p.setFechaValidacion(LocalDateTime.now().withNano(0));
        Pago g = pagoRepo.saveAndFlush(p);
        var actualizado = reciboService.recalcular(g.getRecibo());
        if ("PAGADO".equals(actualizado.getEstado())) actualizado.setFechaPago(g.getFechaPago().toLocalDate());
        morosidad.actualizar(actualizado.getUnidad().getId());
        return g;
    }

    /** La administración rechaza el pago (comprobante falso, ilegible, monto distinto...). */
    @Transactional
    public Pago rechazar(Long id, String motivo) {
        Pago p = bloquearPago(id);
        exigirEnRevision(p);
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Indique el motivo del rechazo");
        }
        p.setEstado("RECHAZADO");
        p.setObservacion(motivo.trim().length() > 200 ? motivo.trim().substring(0, 200) : motivo.trim());
        p.setFechaValidacion(LocalDateTime.now().withNano(0));
        return pagoRepo.save(p);
    }

    /** Guarda el comprobante (JPG, PNG o PDF) en la carpeta de comprobantes. */
    @Transactional
    public Pago subirComprobante(Long id, MultipartFile archivo) {
        Pago p = bloquearPago(id);
        if (!"EN_REVISION".equals(p.getEstado()) && !("VALIDADO".equals(p.getEstado()) && p.getComprobante() == null)) {
            throw new IllegalStateException("El pago no admite un nuevo comprobante");
        }
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Seleccione el archivo del comprobante");
        }
        String original = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!EXTENSIONES.contains(ext)) {
            throw new IllegalArgumentException("El comprobante debe ser una imagen JPG/PNG o un PDF");
        }
        String nombre = "pago-" + id + "-" + System.currentTimeMillis() + "." + ext;
        try (InputStream in = archivo.getInputStream()) {
            Files.createDirectories(carpeta);
            Files.copy(in, carpeta.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new java.io.UncheckedIOException("No se pudo guardar el comprobante", ex);
        }
        borrarArchivo(p.getComprobante());
        p.setComprobante(nombre);
        return pagoRepo.save(p);
    }

    /** Ruta del archivo del comprobante (404 si el pago no tiene). */
    public Path archivoComprobante(Long id) {
        Pago p = buscarPorId(id);
        if (p.getComprobante() == null) {
            throw new RecursoNoEncontradoException("El pago #" + id + " no tiene comprobante");
        }
        Path ruta = carpeta.resolve(p.getComprobante()).normalize();
        if (!ruta.startsWith(carpeta) || !Files.exists(ruta)) {
            throw new RecursoNoEncontradoException("No se encontró el archivo del comprobante");
        }
        return ruta;
    }

    private Cuota bloquearCuotaDePago(Long id) {
        Long recibo = pagoRepo.reciboId(id).orElseThrow(() -> new RecursoNoEncontradoException("El pago no existe"));
        return reciboRepo.findLockedById(recibo).orElseThrow(() -> new RecursoNoEncontradoException("El recibo no existe"));
    }

    private Pago bloquearPago(Long id) {
        return pagoRepo.findLockedById(id).orElseThrow(() -> new RecursoNoEncontradoException("El pago no existe"));
    }

    private static void exigirEnRevision(Pago p) {
        if (!"EN_REVISION".equals(p.getEstado())) {
            throw new IllegalStateException("El pago #" + p.getId() + " ya fue " + p.getEstado().toLowerCase());
        }
    }

    private void borrarArchivo(String nombre) {
        if (nombre == null) {
            return;
        }
        try {
            Path ruta = carpeta.resolve(nombre).normalize();
            if (ruta.startsWith(carpeta)) {
                Files.deleteIfExists(ruta);
            }
        } catch (IOException ignorado) {
            // si no se puede borrar el archivo viejo no es grave
        }
    }
}
