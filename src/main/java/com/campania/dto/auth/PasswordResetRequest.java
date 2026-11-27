package com.campania.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetRequest(
		@NotBlank(message = "El token es obligatorio.")
		@Size(max = 100, message = "El token no tiene un formato válido.")
		String token,
		@NotBlank(message = "La nueva clave es obligatoria.")
		@Size(min = 12, max = 72, message = "La nueva clave debe tener entre 12 y 72 caracteres.")
		String nuevaClave
) {
}
