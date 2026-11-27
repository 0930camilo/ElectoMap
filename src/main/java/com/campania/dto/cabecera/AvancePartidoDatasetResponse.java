package com.campania.dto.cabecera;

import java.math.BigDecimal;
import java.util.List;

public record AvancePartidoDatasetResponse(
		String partidoSeleccionado,
		String colorPartido,
		long votosValidosHistoricosComparables,
		long votosHistoricosPartido,
		BigDecimal porcentajeHistoricoPartido,
		long totalRegistrosOrganizacion,
		long registrosEnCabecerasComparables,
		long posiblesVotantesRegistradosComparables,
		long registrosNoInteresadosComparables,
		long cabecerasComparables,
		long cabecerasSinCoincidenciaHistorica,
		long diferenciaContraReferenciaHistorica,
		BigDecimal avancePorcentualReferencia,
		boolean registrosIgualanReferenciaNumerica,
		String aclaracion,
		List<AvancePartidoCabeceraResponse> avancePorCabecera
) {
}