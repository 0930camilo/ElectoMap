package com.campania.dto.redsocial;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RedSocialRequest(
		@NotBlank(message = "El nombre de la red social es obligatorio.")
		@Size(max = 100, message = "El nombre no puede superar 100 caracteres.")
		String nombre,
		@NotBlank(message = "El enlace de la red social es obligatorio.")
		@Size(max = 500, message = "El enlace no puede superar 500 caracteres.")
		String enlace,
		boolean activa
) {
}

