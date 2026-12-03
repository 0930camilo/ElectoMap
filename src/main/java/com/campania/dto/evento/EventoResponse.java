package com.campania.dto.evento;

import java.time.LocalDateTime;

public record EventoResponse(
		Long id,
		String titulo,
		String tipo,
		String descripcion,
		LocalDateTime fechaHora,
		String lugar,
		Long administradorId,
		String administradorUsername,
		LocalDateTime fechaCreacion,
		LocalDateTime fechaActualizacion,
		Long fraseLiderId,
		String fraseLiderTexto
) {
}