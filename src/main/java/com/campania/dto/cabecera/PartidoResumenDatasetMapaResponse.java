package com.campania.dto.cabecera;

import java.math.BigDecimal;

public record PartidoResumenDatasetMapaResponse(
		String partido,
		long votos,
		BigDecimal porcentajeVotosValidos,
		long diferenciaVotosContraGanador,
		BigDecimal diferenciaPorcentualContraGanador,
		String color
) {
}
