package com.campania.dto.cabecera;

import java.math.BigDecimal;

public record CabeceraCoberturaOrganizacionResponse(
		Long cabeceraId,
		String nombre,
		BigDecimal latitud,
		BigDecimal longitud,
		long votantesRegistrados,
		BigDecimal porcentajeRegistrosOrganizacion,
		boolean tieneCoordenadas,
		boolean coincidenciaHistoricaPorNombre,
		String metodoCoincidenciaHistorica,
		BigDecimal distanciaHistoricaKm,
		String colorMarcador,
		CabeceraDatasetMapaResponse resultadoHistorico
) {
}
