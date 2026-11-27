package com.campania.ai.tools;

import com.campania.ai.service.AiDataService;
import com.campania.repository.VotanteRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ElectoMapAiTools {

	private final AiDataService aiDataService;

	public ElectoMapAiTools(AiDataService aiDataService) {
		this.aiDataService = aiDataService;
	}

	@Tool(description = "Consulta los conteos de votantes registrados, puestos y mesas en un municipio.")
	public Object consultarEstadisticasMunicipio(
			@ToolParam(description = "Nombre del municipio que aparece en los registros") String municipio) {
		return estadisticasOInexistente(municipio);
	}

	@Tool(description = "Consulta el censo electoral oficial de un municipio. El sistema no almacena el censo oficial.")
	public String consultarCensoElectoral(
			@ToolParam(description = "Nombre del municipio") String municipio) {
		aiDataService.validarMunicipio(municipio);
		return "El censo electoral oficial no está almacenado en ElectoMap; no es posible proporcionar esa cifra.";
	}

	@Tool(description = "Cuenta las mesas distintas que aparecen en los registros de votantes para un municipio.")
	public Object consultarMesas(
			@ToolParam(description = "Nombre del municipio") String municipio) {
		var stats = aiDataService.consultarMunicipio(municipio);
		return stats == null ? Map.of("municipio", municipio.trim(), "mesasRegistradas", 0)
				: Map.of("municipio", stats.getMunicipio(), "mesasRegistradas", stats.getMesas());
	}

	@Tool(description = "Consulta el número de puestos de votación distintos registrados en un municipio.")
	public Object consultarPuestos(
			@ToolParam(description = "Nombre del municipio") String municipio) {
		return Map.of("municipio", aiDataService.validarMunicipio(municipio),
				"puestosRegistrados", aiDataService.consultarPuestos(municipio));
	}

	@Tool(description = "Compara conteos registrados de dos municipios; son registros de ElectoMap, no cifras oficiales.")
	public Object compararMunicipios(
			@ToolParam(description = "Primer municipio") String municipioA,
			@ToolParam(description = "Segundo municipio") String municipioB) {
		return Map.of("municipioA", estadisticasOInexistente(municipioA),
				"municipioB", estadisticasOInexistente(municipioB));
	}

	@Tool(description = "Consulta la distribución de votantes por sexo. ElectoMap no tiene un campo de sexo.")
	public String consultarDistribucionPorSexo() {
		return "ElectoMap no registra sexo o género en sus datos de votantes, por lo que no se puede calcular esta distribución.";
	}

	@Tool(description = "Devuelve datos agregados verificados que pueden utilizarse para un gráfico de municipio.")
	public Object consultarDatosParaGrafico(
			@ToolParam(description = "Nombre del municipio") String municipio) {
		return estadisticasOInexistente(municipio);
	}

	private Object estadisticasOInexistente(String municipio) {
		VotanteRepository.MunicipioStats stats = aiDataService.consultarMunicipio(municipio);
		if (stats == null) {
			return Map.of("municipio", municipio.trim(), "encontrado", false,
					"mensaje", "No hay registros con ese nombre de municipio en el ámbito autorizado.");
		}
		return Map.of("municipio", stats.getMunicipio(), "encontrado", true,
				"votantesRegistrados", stats.getVotantes(), "puestosDistintos", stats.getPuestos(),
				"mesasDistintasRegistradas", stats.getMesas());
	}
}
