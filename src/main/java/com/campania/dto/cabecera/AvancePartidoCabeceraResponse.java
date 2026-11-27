package com.campania.dto.cabecera;

import java.math.BigDecimal;
import java.util.Map;

public record AvancePartidoCabeceraResponse(
		Long cabeceraId,
		String nombre,
		BigDecimal latitud,
		BigDecimal longitud,
		long votosHistoricosPartido,
		BigDecimal porcentajeHistoricoPartido,
		long posiblesVotantesRegistrados,
		long registrosNoInteresados,
		Map<String, Long> registrosPorEstado,
		String metodoCoincidenciaHistorica,
		BigDecimal distanciaHistoricaKm,
		long diferenciaContraReferenciaHistorica,
		BigDecimal avancePorcentualReferencia
) {
}