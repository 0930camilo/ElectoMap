package com.campania.dto.cabecera;

import java.math.BigDecimal;
import java.util.List;

public record ResumenGeneralDatasetMapaResponse(
		long totalVotosValidos,
		String partidoGanadorHistorico,
		String colorGanadorHistorico,
		long diferenciaVotosPrimerSegundo,
		BigDecimal diferenciaPorcentualPrimerSegundo,
		List<PartidoResumenDatasetMapaResponse> partidos
) {
}
