package condominio.mappers;

import condominio.dto.*;
import condominio.entities.*;

/** Traduce los contratos HTTP a modelos internos y viceversa. */
public final class ModelosApi {
    private ModelosApi() {}

    public static RepartoResponse respuesta(condominio.services.PeriodoService.Reparto reparto) {
        var cuotas = reparto.cuotas().stream().map(cuota -> new RepartoResponse.CuotaRepartida(
                respuesta(cuota.unidad()), cuota.porcentaje(), cuota.subtotal(),
                cuota.conceptos().stream().map(concepto -> new RepartoResponse.Concepto(
                        respuesta(concepto.categoria()), concepto.totalCategoria(), concepto.monto())).toList())).toList();
        return new RepartoResponse(reparto.total(), cuotas);
    }

    public static AreaComun modelo(AreaComunRequest r) {
        var e = new AreaComun();
        if (r.condominio != null) {
            var referencia = new Condominio();
            referencia.setId(r.condominio.id());
            e.setCondominio(referencia);
        }
        e.setNombre(r.nombre);
        e.setCapacidad(r.capacidad);
        e.setTarifa(r.tarifa);
        e.setEstado(r.estado);
        return e;
    }

    public static AreaComunResponse respuesta(AreaComun e) {
        if (e == null) return null;
        return new AreaComunResponse(
                e.getId(),
                respuesta(e.getCondominio()),
                e.getNombre(),
                e.getCapacidad(),
                e.getTarifa(),
                e.getEstado());
    }

    public static Bloque modelo(BloqueRequest r) {
        var e = new Bloque();
        if (r.condominio != null) {
            var referencia = new Condominio();
            referencia.setId(r.condominio.id());
            e.setCondominio(referencia);
        }
        e.setNombre(r.nombre);
        e.setTipo(r.tipo);
        e.setNroPisos(r.nroPisos);
        e.setDescripcion(r.descripcion);
        return e;
    }

    public static BloqueResponse respuesta(Bloque e) {
        if (e == null) return null;
        return new BloqueResponse(
                e.getId(),
                respuesta(e.getCondominio()),
                e.getNombre(),
                e.getTipo(),
                e.getNroPisos(),
                e.getDescripcion());
    }

    public static CategoriaGasto modelo(CategoriaGastoRequest r) {
        var e = new CategoriaGasto();
        e.setNombre(r.nombre);
        e.setDescripcion(r.descripcion);
        e.setActiva(r.activa);
        return e;
    }

    public static CategoriaGastoResponse respuesta(CategoriaGasto e) {
        if (e == null) return null;
        return new CategoriaGastoResponse(
                e.getId(),
                e.getNombre(),
                e.getDescripcion(),
                e.getActiva());
    }

    public static Condominio modelo(CondominioRequest r) {
        var e = new Condominio();
        e.setNombre(r.nombre);
        e.setRuc(r.ruc);
        e.setDireccion(r.direccion);
        e.setDistrito(r.distrito);
        e.setTelefono(r.telefono);
        e.setCorreo(r.correo);
        e.setAdministrador(r.administrador);
        e.setTelefonoAdmin(r.telefonoAdmin);
        e.setCorreoAdmin(r.correoAdmin);
        e.setBanco(r.banco);
        e.setNroCuenta(r.nroCuenta);
        e.setDiaVencimiento(r.diaVencimiento);
        e.setTasaMora(r.tasaMora);
        return e;
    }

    public static CondominioResponse respuesta(Condominio e) {
        if (e == null) return null;
        return new CondominioResponse(
                e.getId(),
                e.getNombre(),
                e.getRuc(),
                e.getDireccion(),
                e.getDistrito(),
                e.getTelefono(),
                e.getCorreo(),
                e.getAdministrador(),
                e.getTelefonoAdmin(),
                e.getCorreoAdmin(),
                e.getBanco(),
                e.getNroCuenta(),
                e.getDiaVencimiento(),
                e.getTasaMora(),
                e.getDiasGracia());
    }

    public static Empleado modelo(EmpleadoRequest r) {
        var e = new Empleado();
        if (r.condominio != null) {
            var referencia = new Condominio();
            referencia.setId(r.condominio.id());
            e.setCondominio(referencia);
        }
        if (r.persona != null) {
            var referencia = new Residente();
            referencia.setId(r.persona.id());
            e.setPersona(referencia);
        }
        e.setCargo(r.cargo);
        e.setTurno(r.turno);
        e.setFechaContratacion(r.fechaContratacion);
        e.setSueldo(r.sueldo);
        e.setEstado(r.estado);
        return e;
    }

    public static EmpleadoResponse respuesta(Empleado e) {
        if (e == null) return null;
        return new EmpleadoResponse(
                e.getId(),
                respuesta(e.getCondominio()),
                respuesta(e.getPersona()),
                e.getCargo(),
                e.getTurno(),
                e.getFechaContratacion(),
                e.getSueldo(),
                e.getEstado());
    }

    public static Gasto modelo(GastoRequest r) {
        var e = new Gasto();
        if (r.periodo != null) {
            var referencia = new Periodo();
            referencia.setId(r.periodo.id());
            e.setPeriodo(referencia);
        }
        if (r.categoria != null) {
            var referencia = new CategoriaGasto();
            referencia.setId(r.categoria.id());
            e.setCategoria(referencia);
        }
        if (r.proveedor != null) {
            var referencia = new Proveedor();
            referencia.setId(r.proveedor.id());
            e.setProveedor(referencia);
        }
        e.setDescripcion(r.descripcion);
        e.setNroFactura(r.nroFactura);
        e.setFechaEmision(r.fechaEmision);
        e.setMonto(r.monto);
        return e;
    }

    public static GastoResponse respuesta(Gasto e) {
        if (e == null) return null;
        return new GastoResponse(
                e.getId(),
                respuesta(e.getPeriodo()),
                respuesta(e.getCategoria()),
                respuesta(e.getProveedor()),
                e.getDescripcion(),
                e.getNroFactura(),
                e.getFechaEmision(),
                e.getMonto());
    }

    public static Incidencia modelo(IncidenciaRequest r) {
        var e = new Incidencia();
        if (r.condominio != null) {
            var referencia = new Condominio();
            referencia.setId(r.condominio.id());
            e.setCondominio(referencia);
        }
        if (r.unidad != null) {
            var referencia = new Departamento();
            referencia.setId(r.unidad.id());
            e.setUnidad(referencia);
        }
        if (r.gasto != null) {
            var referencia = new Gasto();
            referencia.setId(r.gasto.id());
            e.setGasto(referencia);
        }
        e.setTitulo(r.titulo);
        e.setUbicacion(r.ubicacion);
        e.setDescripcion(r.descripcion);
        e.setEncargado(r.encargado);
        e.setPrioridad(r.prioridad);
        e.setEstado(r.estado);
        e.setRegistrada(r.registrada);
        e.setCerrada(r.cerrada);
        return e;
    }

    public static IncidenciaResponse respuesta(Incidencia e) {
        if (e == null) return null;
        return new IncidenciaResponse(
                e.getId(),
                respuesta(e.getCondominio()),
                respuesta(e.getUnidad()),
                respuesta(e.getGasto()),
                e.getTitulo(),
                e.getUbicacion(),
                e.getDescripcion(),
                e.getEncargado(),
                e.getPrioridad(),
                e.getEstado(),
                e.getRegistrada(),
                e.getCerrada());
    }

    public static Pago modelo(PagoRequest r) {
        var e = new Pago();
        if (r.recibo != null) {
            var referencia = new Cuota();
            referencia.setId(r.recibo.id());
            e.setRecibo(referencia);
        }
        if (r.persona != null) {
            var referencia = new Residente();
            referencia.setId(r.persona.id());
            e.setPersona(referencia);
        }
        e.setFechaPago(r.fechaPago);
        e.setMonto(r.monto);
        e.setMetodoPago(r.metodoPago);
        e.setNroOperacion(r.nroOperacion);
        e.setObservacion(r.observacion);
        return e;
    }

    public static PagoResponse respuesta(Pago e) {
        if (e == null) return null;
        return new PagoResponse(
                e.getId(),
                respuesta(e.getRecibo()),
                respuesta(e.getPersona()),
                e.getFechaPago(),
                e.getMonto(),
                e.getMetodoPago(),
                e.getNroOperacion(),
                e.getComprobante(),
                e.getEstado(),
                e.getFechaValidacion(),
                e.getObservacion());
    }

    public static Periodo modelo(PeriodoRequest r) {
        var e = new Periodo();
        if (r.condominio != null) {
            var referencia = new Condominio();
            referencia.setId(r.condominio.id());
            e.setCondominio(referencia);
        }
        e.setAnio(r.anio);
        e.setMes(r.mes);
        e.setMetodoReparto(r.metodoReparto);
        e.setFechaEmision(r.fechaEmision);
        e.setFechaVencimiento(r.fechaVencimiento);
        e.setTotalGastos(r.totalGastos);
        e.setEstado(r.estado);
        return e;
    }

    public static PeriodoResponse respuesta(Periodo e) {
        if (e == null) return null;
        return new PeriodoResponse(
                e.getId(),
                respuesta(e.getCondominio()),
                e.getAnio(),
                e.getMes(),
                e.getMetodoReparto(),
                e.getFechaEmision(),
                e.getFechaVencimiento(),
                e.getTotalGastos(),
                e.getEstado(),
                e.getEtiqueta());
    }

    public static Residente modelo(PersonaRequest r) {
        var e = new Residente();
        e.setTipoDocumento(r.tipoDocumento);
        e.setNroDocumento(r.nroDocumento);
        e.setNombres(r.nombres);
        e.setApellidos(r.apellidos);
        e.setTelefono(r.telefono);
        e.setCorreo(r.correo);
        return e;
    }

    public static PersonaResponse respuesta(Residente e) {
        if (e == null) return null;
        return new PersonaResponse(
                e.getId(),
                e.getTipoDocumento(),
                e.getNroDocumento(),
                e.getNombres(),
                e.getApellidos(),
                e.getTelefono(),
                e.getCorreo(),
                e.isTieneCuenta());
    }

    public static Proveedor modelo(ProveedorRequest r) {
        var e = new Proveedor();
        if (r.categoria != null) {
            var referencia = new CategoriaGasto();
            referencia.setId(r.categoria.id());
            e.setCategoria(referencia);
        }
        e.setRazonSocial(r.razonSocial);
        e.setRuc(r.ruc);
        e.setContacto(r.contacto);
        e.setTelefono(r.telefono);
        e.setCorreo(r.correo);
        return e;
    }

    public static ProveedorResponse respuesta(Proveedor e) {
        if (e == null) return null;
        return new ProveedorResponse(
                e.getId(),
                respuesta(e.getCategoria()),
                e.getRazonSocial(),
                e.getRuc(),
                e.getContacto(),
                e.getTelefono(),
                e.getCorreo());
    }

    public static ReciboResponse respuesta(Cuota e) {
        if (e == null) return null;
        return new ReciboResponse(
                e.getId(),
                respuesta(e.getPeriodo()),
                respuesta(e.getUnidad()),
                respuesta(e.getResponsable()),
                e.getNroRecibo(),
                e.getAlicuotaAplicada(),
                e.getFechaEmision(),
                e.getFechaVencimiento(),
                e.getSubtotal(),
                e.getMora(),
                e.getTotal(),
                e.getMontoPagado(),
                e.getSaldo(),
                e.getEstado(),
                e.getFechaPago());
    }

    public static ReciboDetalleResponse respuesta(ReciboDetalle e) {
        if (e == null) return null;
        return new ReciboDetalleResponse(
                e.getId(),
                respuesta(e.getCategoria()),
                e.getTotalCategoria(),
                e.getMonto());
    }

    public static Departamento modelo(UnidadRequest r) {
        var e = new Departamento();
        if (r.bloque != null) {
            var referencia = new Bloque();
            referencia.setId(r.bloque.id());
            e.setBloque(referencia);
        }
        e.setNumero(r.numero);
        e.setPiso(r.piso);
        e.setTipo(r.tipo);
        e.setAreaM2(r.areaM2);
        e.setAlicuota(r.alicuota);
        e.setEstado(r.estado);
        e.setPrecio(r.precio);
        e.setEstadoLimpieza(r.estadoLimpieza);
        e.setProyectada(r.proyectada);
        e.setCapacidad(r.capacidad);
        e.setDescripcion(r.descripcion);
        return e;
    }

    public static UnidadResponse respuesta(Departamento e) {
        if (e == null) return null;
        return new UnidadResponse(
                e.getId(),
                respuesta(e.getBloque()),
                e.getNumero(),
                e.getPiso(),
                e.getTipo(),
                e.getAreaM2(),
                e.getAlicuota(),
                e.getEstado(),
                e.getPrecio(),
                e.getEstadoLimpieza(),
                e.getProyectada(),
                e.getCapacidad(),
                e.getDescripcion(),
                e.getDisponibilidad(),
                e.isMora());
    }

    public static UnidadPersona modelo(UnidadPersonaRequest r) {
        var e = new UnidadPersona();
        if (r.unidad != null) {
            var referencia = new Departamento();
            referencia.setId(r.unidad.id());
            e.setUnidad(referencia);
        }
        if (r.persona != null) {
            var referencia = new Residente();
            referencia.setId(r.persona.id());
            e.setPersona(referencia);
        }
        e.setRol(r.rol);
        e.setReside(r.reside);
        e.setResponsablePago(r.responsablePago);
        e.setFechaInicio(r.fechaInicio);
        e.setFechaFin(r.fechaFin);
        e.setObservacion(r.observacion);
        return e;
    }

    public static UnidadPersonaResponse respuesta(UnidadPersona e) {
        if (e == null) return null;
        return new UnidadPersonaResponse(
                e.getId(),
                respuesta(e.getUnidad()),
                respuesta(e.getPersona()),
                e.getRol(),
                e.getReside(),
                e.getResponsablePago(),
                e.getFechaInicio(),
                e.getFechaFin(),
                e.getObservacion(),
                e.getActivo());
    }
}
