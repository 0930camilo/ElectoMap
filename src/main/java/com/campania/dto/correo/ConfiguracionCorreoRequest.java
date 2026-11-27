package com.campania.dto.correo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfiguracionCorreoRequest(
		@NotBlank(message = "La clave de aplicación SMTP es obligatoria.")
		@Size(max = 500)
		String claveAplicacion
) {
}
