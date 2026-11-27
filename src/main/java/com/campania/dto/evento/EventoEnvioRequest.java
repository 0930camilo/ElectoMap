package com.campania.dto.evento;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record EventoEnvioRequest(
		@NotEmpty(message = "Selecciona al menos un líder.")
		@Size(max = 100, message = "Puedes seleccionar como máximo 100 líderes.")
		List<@NotNull(message = "El identificador del líder es obligatorio.")
				@Positive(message = "El identificador del líder debe ser positivo.") Long> liderIds
) {
}
