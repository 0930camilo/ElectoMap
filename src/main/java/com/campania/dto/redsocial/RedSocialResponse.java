package com.campania.dto.redsocial;

import java.time.LocalDateTime;

public record RedSocialResponse(
		Long id,
		String nombre,
		String enlace,
		boolean activa,
		LocalDateTime fechaCreacion,
		LocalDateTime fechaActualizacion
) {
}

