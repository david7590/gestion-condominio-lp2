package condominio.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(@Schema(description = "Rol de la cuenta autenticada") String rol) {}
