package com.campania.dto.cabecera;

import com.campania.entity.EstadoCabecera;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CabeceraResponse(
		Long id,
		String nombre,
		String descripcion,
		String zona,
		BigDecimal latitud,
		BigDecimal longitud,
		EstadoCabecera estado,
		Long administradorId,
		String administradorUsername,
		long lideresAsignados,
		long cantidadVotantes,
		LocalDateTime fechaCreacion,
		LocalDateTime fechaActualizacion
) {
}
