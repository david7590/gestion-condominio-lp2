package condominio.dto;

import condominio.entities.Reglas;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.*;

public class CondominioRequest {
    @Schema(name = "nombre")
    @NotBlank(message = "Nombre es obligatorio") @Size(max = 100, message = "Nombre: máximo 100 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Nombre: " + Reglas.MSG_TEXTO) public String nombre;

    @Schema(name = "ruc")
    @NotBlank(message = "RUC es obligatorio") @Pattern(regexp = Reglas.RUC, message = Reglas.MSG_RUC) public String ruc;

    @Schema(name = "direccion")
    @NotBlank(message = "Dirección es obligatoria") @Size(max = 200, message = "Dirección: máximo 200 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Dirección: " + Reglas.MSG_TEXTO) public String direccion;

    @Schema(name = "distrito")
    @Size(max = 60, message = "Distrito: máximo 60 caracteres") @Pattern(regexp = Reglas.NOMBRE, message = "Distrito: " + Reglas.MSG_NOMBRE) public String distrito;

    @Schema(name = "telefono")
    @Pattern(regexp = Reglas.TELEFONO, message = Reglas.MSG_TELEFONO) public String telefono;

    @Schema(name = "correo")
    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO) @Size(max = 100) public String correo;

    @Schema(name = "administrador")
    @NotBlank(message = "Administrador es obligatorio") @Size(max = 120, message = "Administrador: máximo 120 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Administrador: " + Reglas.MSG_TEXTO) public String administrador;

    @Schema(name = "telefonoAdmin")
    @Pattern(regexp = Reglas.TELEFONO, message = "Teléfono de la administración: solo números, de 7 a 9 dígitos") public String telefonoAdmin;

    @Schema(name = "correoAdmin")
    @Pattern(regexp = Reglas.CORREO, message = Reglas.MSG_CORREO) @Size(max = 100) public String correoAdmin;

    @Schema(name = "banco")
    @Size(max = 60, message = "Banco: máximo 60 caracteres") @Pattern(regexp = Reglas.TEXTO, message = "Banco: " + Reglas.MSG_TEXTO) public String banco;

    @Schema(name = "nroCuenta")
    @Size(max = 30, message = "N.º de cuenta: máximo 30 caracteres") @Pattern(regexp = Reglas.CUENTA, message = "N.º de cuenta: solo números y guiones, de 10 a 30 caracteres") public String nroCuenta;

    @Schema(name = "diaVencimiento")
    @NotNull(message = "Día de vencimiento es obligatorio") @Min(value = 1, message = "Día de vencimiento: entre 1 y 28") @Max(value = 28, message = "Día de vencimiento: entre 1 y 28") public Integer diaVencimiento = 15;

    @Schema(name = "tasaMora")
    @NotNull(message = "Tasa de mora es obligatoria") @DecimalMin(value = "0.00", message = "Tasa de mora: no puede ser negativa") @DecimalMax(value = "10.00", message = "Tasa de mora: máximo 10 %") @Digits(integer = 3, fraction = 2) public BigDecimal tasaMora = new BigDecimal("1.00");
}
