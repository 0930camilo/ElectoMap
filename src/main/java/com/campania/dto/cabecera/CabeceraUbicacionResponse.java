package com.campania.dto.cabecera;

import com.campania.entity.EstadoCabecera;

import java.math.BigDecimal;
import java.util.List;

public record CabeceraUbicacionResponse(
		Long id,
		String nombre,
		String zona,
		BigDecimal latitud,
		BigDecimal longitud,
		EstadoCabecera estado,
		long lideresAsignados,
		List<String> lideres,
		long cantidadVotantes
) {
}
