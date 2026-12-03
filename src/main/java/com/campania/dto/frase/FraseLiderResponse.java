package com.campania.dto.frase;

import java.time.LocalDateTime;

public record FraseLiderResponse(
		Long id,
		String texto,
		boolean activa,
		boolean predeterminada,
		LocalDateTime fechaCreacion,
		LocalDateTime fechaActualizacion
) {
}

