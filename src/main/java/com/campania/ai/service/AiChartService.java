package com.campania.ai.service;

import com.campania.ai.dto.ChartData;
import com.campania.ai.dto.ChartDataset;
import com.campania.ai.dto.CompareChartRequest;
import com.campania.repository.VotanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AiChartService {

	private final AiDataService aiDataService;

	public AiChartService(AiDataService aiDataService) {
		this.aiDataService = aiDataService;
	}

	public ChartData municipio(String nombre) {
		var stats = aiDataService.consultarMunicipio(nombre);
		if (stats == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No hay datos registrados para el municipio solicitado.");
		}
		return new ChartData("BAR", "Registros en " + stats.getMunicipio(),
				List.of("Votantes registrados", "Puestos distintos", "Mesas distintas registradas"),
				List.of(new ChartDataset("Registros vigentes en ElectoMap",
						List.of(stats.getVotantes(), stats.getPuestos(), stats.getMesas()))));
	}

	public ChartData comparar(CompareChartRequest request) {
		var stats = request.municipios().stream()
				.map(aiDataService::consultarMunicipio)
				.toList();
		if (stats.stream().anyMatch(java.util.Objects::isNull)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"Uno o más municipios no tienen datos registrados en el ámbito autorizado.");
		}
		return new ChartData("BAR", "Comparación de registros municipales",
				stats.stream().map(VotanteRepository.MunicipioStats::getMunicipio).toList(),
				List.of(
						new ChartDataset("Votantes registrados",
								stats.stream().map(VotanteRepository.MunicipioStats::getVotantes).toList()),
						new ChartDataset("Puestos distintos",
								stats.stream().map(VotanteRepository.MunicipioStats::getPuestos).toList()),
						new ChartDataset("Mesas distintas registradas",
								stats.stream().map(VotanteRepository.MunicipioStats::getMesas).toList())
				));
	}
}
