package com.campania.dto.frase;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FraseLiderRequest(
		@NotBlank(message = "La frase es obligatoria.")
		@Size(max = 300, message = "La frase no puede superar 300 caracteres.")
		String texto,
		boolean activa,
		boolean predeterminada
) {
}

