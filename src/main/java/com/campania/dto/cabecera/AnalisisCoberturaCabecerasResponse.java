package com.campania.dto.cabecera;

import java.util.List;

public record AnalisisCoberturaCabecerasResponse(
		long totalVotantesRegistrados,
		int totalCabecerasAdministrador,
		int cabecerasConCoordenadas,
		int cabecerasConCoincidenciaHistorica,
		ResumenGeneralDatasetMapaResponse resumenHistoricoGeneral,
		List<CabeceraCoberturaOrganizacionResponse> cabeceras,
		List<String> recomendacionesOperativas
) {
}
