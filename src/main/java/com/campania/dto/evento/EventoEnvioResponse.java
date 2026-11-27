package com.campania.dto.evento;

import java.util.List;

public record EventoEnvioResponse(
		Long eventoId,
		int solicitados,
		int enviados,
		List<Long> lideresFallidos
) {
}
