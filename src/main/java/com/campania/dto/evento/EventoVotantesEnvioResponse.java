package com.campania.dto.evento;

import java.util.List;

public record EventoVotantesEnvioResponse(
		Long eventoId,
		int lideresSeleccionados,
		int votantesEncontrados,
		int omitidosSinConsentimiento,
		int omitidosSinTelefono,
		int solicitados,
		int enviados,
		List<Long> votantesFallidos
) {
}
