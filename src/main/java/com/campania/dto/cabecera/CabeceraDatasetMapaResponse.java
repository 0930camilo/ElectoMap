package com.campania.dto.cabecera;

import java.math.BigDecimal;
import java.util.Map;

public record CabeceraDatasetMapaResponse(
		String nombre,
		BigDecimal latitud,
		BigDecimal longitud,
		Map<String, Integer> votosPorPartido,
		Map<String, BigDecimal> porcentajeVotosValidos,
		String partidoGanadorHistorico,
		String color
) {
}
