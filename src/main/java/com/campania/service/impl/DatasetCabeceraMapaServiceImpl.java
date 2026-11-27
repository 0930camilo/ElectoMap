package com.campania.service.impl;

import com.campania.dto.cabecera.CabeceraDatasetMapaResponse;
import com.campania.dto.cabecera.AnalisisCoberturaCabecerasResponse;
import com.campania.dto.cabecera.CabeceraCoberturaOrganizacionResponse;
import com.campania.dto.cabecera.AvancePartidoCabeceraResponse;
import com.campania.dto.cabecera.AvancePartidoDatasetResponse;
import com.campania.dto.cabecera.PartidoResumenDatasetMapaResponse;
import com.campania.dto.cabecera.ResumenGeneralDatasetMapaResponse;
import com.campania.entity.Cabecera;
import com.campania.entity.EstadoVotante;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import com.campania.service.DatasetCabeceraMapaService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DatasetCabeceraMapaServiceImpl implements DatasetCabeceraMapaService {

	private static final Map<String, String> PARTY_COLORS = Map.of(
			"liberal", "#C8102E",
			"consecervador", "#1D4ED8",
			"independiente", "#6B7280");
	private static final String COLOR_SIN_RESULTADO_HISTORICO = "#6B7280";
	private static final double RADIO_MAXIMO_COINCIDENCIA_KM = 5.0;
	private static final double RADIO_COINCIDENCIA_EXACTA_KM = 0.05;

	private final List<CabeceraDatasetMapaResponse> cabeceras;
	private final CabeceraRepository cabeceraRepository;
	private final VotanteRepository votanteRepository;
	private final UsuarioRepository usuarioRepository;

	public DatasetCabeceraMapaServiceImpl(
			ObjectMapper objectMapper,
			CabeceraRepository cabeceraRepository,
			VotanteRepository votanteRepository,
			UsuarioRepository usuarioRepository
	) {
		this.cabeceraRepository = cabeceraRepository;
		this.votanteRepository = votanteRepository;
		this.usuarioRepository = usuarioRepository;
		try {
			ClassPathResource resource = new ClassPathResource(
					"entrenamiento/cabeceras-mapa.json");
			this.cabeceras = List.copyOf(objectMapper.readValue(
					resource.getInputStream(),
					new TypeReference<List<CabeceraDatasetMapaResponse>>() {
					}));
		} catch (IOException exception) {
			throw new IllegalStateException(
					"No se pudo cargar el dataset de cabeceras para el mapa.", exception);
		}
	}

	@Override
	public List<CabeceraDatasetMapaResponse> listarCabeceras() {
		return cabeceras;
	}

	@Override
	public ResumenGeneralDatasetMapaResponse obtenerResumenGeneral() {
		return calcularResumenGeneral();
	}

	@Override
	public AnalisisCoberturaCabecerasResponse obtenerAnalisisCoberturaAdministrador() {
		Usuario administrador = administradorAutenticado();
		String username = administrador.getUsername();
		Map<Long, Long> registrosPorCabecera = votanteRepository
				.contarPorCabeceraDeAdministrador(username).stream()
				.collect(Collectors.toMap(
						VotanteRepository.GrupoTotal::getId,
						grupo -> grupo.getTotal() == null ? 0L : grupo.getTotal()));

		List<Cabecera> cabecerasAdministrador = cabeceraRepository
				.findAllByUsuario_Username(username).stream()
				.sorted(Comparator.comparing(Cabecera::getNombre, String.CASE_INSENSITIVE_ORDER))
				.toList();
		Map<Long, CoincidenciaHistorica> coincidencias = emparejarCabeceras(cabecerasAdministrador);
		long totalRegistros = cabecerasAdministrador.stream()
				.mapToLong(cabecera -> registrosPorCabecera.getOrDefault(cabecera.getId(), 0L))
				.sum();
		int cabecerasConCoordenadas = 0;
		int cabecerasConCoincidenciaHistorica = 0;
		List<CabeceraCoberturaOrganizacionResponse> detalles = new java.util.ArrayList<>();

		for (Cabecera cabecera : cabecerasAdministrador) {
			boolean tieneCoordenadas = cabecera.getLatitud() != null && cabecera.getLongitud() != null;
			if (tieneCoordenadas) {
				cabecerasConCoordenadas++;
			}
			CoincidenciaHistorica coincidencia = coincidencias.get(cabecera.getId());
			CabeceraDatasetMapaResponse historico = coincidencia == null ? null : coincidencia.historico();
			if (historico != null) {
				cabecerasConCoincidenciaHistorica++;
			}
			long registros = registrosPorCabecera.getOrDefault(cabecera.getId(), 0L);
			detalles.add(new CabeceraCoberturaOrganizacionResponse(
					cabecera.getId(),
					cabecera.getNombre(),
					cabecera.getLatitud(),
					cabecera.getLongitud(),
					registros,
					percentage(registros, totalRegistros),
					tieneCoordenadas,
					coincidencia != null && coincidencia.metodo().equals("NOMBRE_EXACTO"),
					coincidencia == null ? null : coincidencia.metodo(),
					coincidencia == null ? null : coincidencia.distanciaKm(),
					historico == null ? COLOR_SIN_RESULTADO_HISTORICO : historico.color(),
					historico));
		}

		List<String> recomendaciones = new java.util.ArrayList<>();
		if (cabecerasConCoordenadas < cabecerasAdministrador.size()) {
			recomendaciones.add(
					"Completa latitud y longitud de las cabeceras que aún no tienen ubicación.");
		}
		if (cabecerasConCoincidenciaHistorica < cabecerasAdministrador.size()) {
			recomendaciones.add(
					"Revisa las cabeceras sin coincidencia por nombre ni por proximidad de coordenadas "
							+ "(radio máximo de 5 km); un código geográfico oficial permitiría una unión más confiable.");
		}
		if (totalRegistros == 0) {
			recomendaciones.add(
					"No hay votantes vigentes registrados en las cabeceras de esta organización.");
		}
		recomendaciones.add(
				"Los registros de la organización son un indicador administrativo agregado; "
						+ "no representan preferencias de voto ni el total del electorado.");

		return new AnalisisCoberturaCabecerasResponse(
				totalRegistros,
				cabecerasAdministrador.size(),
				cabecerasConCoordenadas,
				cabecerasConCoincidenciaHistorica,
				calcularResumenGeneral(),
				List.copyOf(detalles),
				List.copyOf(recomendaciones));
	}

	@Override
	public AvancePartidoDatasetResponse obtenerAvancePartidoAdministrador(String partidoSolicitado) {
		Usuario administrador = administradorAutenticado();
		String partido = normalizarPartido(partidoSolicitado);
		if (!PARTY_COLORS.containsKey(partido)
				|| cabeceras.stream().noneMatch(cabecera -> cabecera.votosPorPartido().containsKey(partido))) {
			throw new BusinessRuleException("El partido seleccionado no existe en el dataset histórico.");
		}

		Map<Long, Map<EstadoVotante, Long>> registrosPorEstadoYCabecera = new HashMap<>();
		votanteRepository.contarPorEstadoYCabeceraDeAdministrador(administrador.getUsername())
				.forEach(row -> registrosPorEstadoYCabecera
						.computeIfAbsent(row.getCabeceraId(), ignored -> new HashMap<>())
						.put(row.getEstado(), row.getTotal() == null ? 0L : row.getTotal()));

		List<Cabecera> cabecerasAdministrador = cabeceraRepository
				.findAllByUsuario_Username(administrador.getUsername()).stream()
				.sorted(Comparator.comparing(Cabecera::getNombre, String.CASE_INSENSITIVE_ORDER))
				.toList();
		Map<Long, CoincidenciaHistorica> coincidencias = emparejarCabeceras(cabecerasAdministrador);
		long totalRegistrosOrganizacion = cabecerasAdministrador.stream()
				.mapToLong(cabecera -> totalRegistros(
						registrosPorEstadoYCabecera.get(cabecera.getId())))
				.sum();
		List<AvancePartidoCabeceraResponse> avancePorCabecera = new java.util.ArrayList<>();
		long votosValidosHistoricos = 0;
		long votosHistoricosPartido = 0;
		long registrosEnCabecerasComparables = 0;
		long posiblesVotantesComparables = 0;
		long registrosNoInteresadosComparables = 0;

		for (Cabecera cabecera : cabecerasAdministrador) {
			CoincidenciaHistorica coincidencia = coincidencias.get(cabecera.getId());
			if (coincidencia == null) {
				continue;
			}
			CabeceraDatasetMapaResponse historico = coincidencia.historico();
			Map<EstadoVotante, Long> estados = registrosPorEstadoYCabecera.getOrDefault(
					cabecera.getId(), Map.of());
			long registros = totalRegistros(estados);
			long noInteresados = estados.getOrDefault(EstadoVotante.NO_INTERESADO, 0L);
			long posiblesVotantes = registros - noInteresados;
			long votosPartido = historico.votosPorPartido().getOrDefault(partido, 0);
			long votosValidos = historico.votosPorPartido().values().stream()
					.mapToLong(Integer::longValue)
					.sum();
			Map<String, Long> estadosRespuesta = estados.entrySet().stream()
					.collect(Collectors.toMap(entry -> entry.getKey().name(), Map.Entry::getValue));

			votosValidosHistoricos += votosValidos;
			votosHistoricosPartido += votosPartido;
			registrosEnCabecerasComparables += registros;
			posiblesVotantesComparables += posiblesVotantes;
			registrosNoInteresadosComparables += noInteresados;
			avancePorCabecera.add(new AvancePartidoCabeceraResponse(
					cabecera.getId(),
					cabecera.getNombre(),
					cabecera.getLatitud(),
					cabecera.getLongitud(),
					votosPartido,
					percentage(votosPartido, votosValidos),
					posiblesVotantes,
					noInteresados,
					Map.copyOf(estadosRespuesta),
					coincidencia.metodo(),
					coincidencia.distanciaKm(),
					votosPartido - posiblesVotantes,
					percentage(posiblesVotantes, votosPartido)));
		}

		if (avancePorCabecera.isEmpty()) {
			throw new BusinessRuleException(
					"No hay cabeceras de su organización que coincidan con el dataset histórico.");
		}
		return new AvancePartidoDatasetResponse(
				partido,
				PARTY_COLORS.get(partido),
				votosValidosHistoricos,
				votosHistoricosPartido,
				percentage(votosHistoricosPartido, votosValidosHistoricos),
				totalRegistrosOrganizacion,
				registrosEnCabecerasComparables,
				posiblesVotantesComparables,
				registrosNoInteresadosComparables,
				avancePorCabecera.size(),
				cabecerasAdministrador.size() - avancePorCabecera.size(),
				votosHistoricosPartido - posiblesVotantesComparables,
				percentage(posiblesVotantesComparables, votosHistoricosPartido),
				posiblesVotantesComparables >= votosHistoricosPartido,
				"La comparación es una referencia histórica agregada. Los registros no son votos, "
						+ "no indican preferencia partidaria ni garantizan el resultado electoral.",
				List.copyOf(avancePorCabecera));
	}

	private ResumenGeneralDatasetMapaResponse calcularResumenGeneral() {
		Map<String, Long> totalsByParty = new HashMap<>();
		cabeceras.forEach(cabecera -> cabecera.votosPorPartido().forEach(
				(party, votes) -> totalsByParty.merge(party, votes.longValue(), Long::sum)));

		long totalValidVotes = totalsByParty.values().stream().mapToLong(Long::longValue).sum();
		if (totalValidVotes == 0 || totalsByParty.size() < 2) {
			throw new IllegalStateException(
					"El dataset no contiene votos suficientes para calcular el resumen general.");
		}

		List<Map.Entry<String, Long>> rankedParties = totalsByParty.entrySet().stream()
				.sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
						.thenComparing(Map.Entry.comparingByKey()))
				.toList();
		Map.Entry<String, Long> winner = rankedParties.get(0);
		Map.Entry<String, Long> runnerUp = rankedParties.get(1);
		BigDecimal winnerPercentage = percentage(winner.getValue(), totalValidVotes);
		BigDecimal runnerUpPercentage = percentage(runnerUp.getValue(), totalValidVotes);

		List<PartidoResumenDatasetMapaResponse> partySummaries = rankedParties.stream()
				.map(entry -> new PartidoResumenDatasetMapaResponse(
						entry.getKey(),
						entry.getValue(),
						percentage(entry.getValue(), totalValidVotes),
						winner.getValue() - entry.getValue(),
						winnerPercentage.subtract(percentage(entry.getValue(), totalValidVotes)),
						PARTY_COLORS.getOrDefault(entry.getKey(), "#6B7280")))
				.toList();

		return new ResumenGeneralDatasetMapaResponse(
				totalValidVotes,
				winner.getKey(),
				PARTY_COLORS.getOrDefault(winner.getKey(), "#6B7280"),
				winner.getValue() - runnerUp.getValue(),
				winnerPercentage.subtract(runnerUpPercentage),
				partySummaries);
	}

	private BigDecimal percentage(long votes, long totalVotes) {
		if (totalVotes == 0) {
			return BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
		}
		return BigDecimal.valueOf(votes)
				.multiply(BigDecimal.valueOf(100))
				.divide(BigDecimal.valueOf(totalVotes), 2, RoundingMode.HALF_UP);
	}

	private long totalRegistros(Map<EstadoVotante, Long> estados) {
		if (estados == null) {
			return 0;
		}
		return estados.values().stream().mapToLong(Long::longValue).sum();
	}

	private String normalizarPartido(String partido) {
		if (partido == null || partido.isBlank()) {
			throw new BusinessRuleException("Debe seleccionar un partido.");
		}
		return partido.trim().toLowerCase(Locale.ROOT);
	}

	private String normalizarNombre(String nombre) {
		return Normalizer.normalize(nombre, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.trim()
				.replaceAll("\\s+", " ")
				.toLowerCase(Locale.ROOT);
	}

	private Map<Long, CoincidenciaHistorica> emparejarCabeceras(List<Cabecera> cabecerasAdministrador) {
		Map<String, CabeceraDatasetMapaResponse> historicoPorNombre = cabeceras.stream()
				.collect(Collectors.toMap(
						cabecera -> normalizarNombre(cabecera.nombre()),
						Function.identity(),
						(anterior, duplicado) -> {
							throw new IllegalStateException(
									"El dataset contiene nombres de cabecera ambiguos tras normalizarlos.");
						}));
		Map<Long, CoincidenciaHistorica> coincidencias = new HashMap<>();
		Set<String> historicosAsignados = new java.util.HashSet<>();

		for (Cabecera cabecera : cabecerasAdministrador) {
			CabeceraDatasetMapaResponse historico = historicoPorNombre.get(
					normalizarNombre(cabecera.getNombre()));
			if (historico != null && historicosAsignados.add(normalizarNombre(historico.nombre()))) {
				coincidencias.put(cabecera.getId(), new CoincidenciaHistorica(
						historico, "NOMBRE_EXACTO", distanciaSiDisponible(cabecera, historico)));
			}
		}

		for (Cabecera cabecera : cabecerasAdministrador) {
			if (coincidencias.containsKey(cabecera.getId())
					|| cabecera.getLatitud() == null || cabecera.getLongitud() == null) {
				continue;
			}
			cabeceras.stream()
					.filter(historico -> !historicosAsignados.contains(normalizarNombre(historico.nombre())))
					.map(historico -> Map.entry(historico,
							distanciaKm(cabecera.getLatitud().doubleValue(), cabecera.getLongitud().doubleValue(),
									historico.latitud().doubleValue(), historico.longitud().doubleValue())))
					.filter(entry -> entry.getValue() <= RADIO_MAXIMO_COINCIDENCIA_KM)
					.min(Map.Entry.<CabeceraDatasetMapaResponse, Double>comparingByValue()
							.thenComparing(entry -> normalizarNombre(entry.getKey().nombre())))
					.ifPresent(entry -> {
						CabeceraDatasetMapaResponse historico = entry.getKey();
						historicosAsignados.add(normalizarNombre(historico.nombre()));
						coincidencias.put(cabecera.getId(), new CoincidenciaHistorica(
								historico,
								entry.getValue() <= RADIO_COINCIDENCIA_EXACTA_KM
										? "COORDENADA_EXACTA" : "COORDENADA_CERCANA",
								BigDecimal.valueOf(entry.getValue()).setScale(2, RoundingMode.HALF_UP)));
					});
		}
		return coincidencias;
	}

	private BigDecimal distanciaSiDisponible(
			Cabecera cabecera,
			CabeceraDatasetMapaResponse historico
	) {
		if (cabecera.getLatitud() == null || cabecera.getLongitud() == null) {
			return null;
		}
		double distance = distanciaKm(
				cabecera.getLatitud().doubleValue(),
				cabecera.getLongitud().doubleValue(),
				historico.latitud().doubleValue(),
				historico.longitud().doubleValue());
		return BigDecimal.valueOf(distance).setScale(2, RoundingMode.HALF_UP);
	}

	private double distanciaKm(double latitudA, double longitudA, double latitudB, double longitudB) {
		double radioTierraKm = 6371.0088;
		double deltaLatitud = Math.toRadians(latitudB - latitudA);
		double deltaLongitud = Math.toRadians(longitudB - longitudA);
		double termino = Math.sin(deltaLatitud / 2) * Math.sin(deltaLatitud / 2)
				+ Math.cos(Math.toRadians(latitudA)) * Math.cos(Math.toRadians(latitudB))
				* Math.sin(deltaLongitud / 2) * Math.sin(deltaLongitud / 2);
		return radioTierraKm * 2 * Math.atan2(Math.sqrt(termino), Math.sqrt(1 - termino));
	}

	private record CoincidenciaHistorica(
			CabeceraDatasetMapaResponse historico,
			String metodo,
			BigDecimal distanciaKm
	) {
	}

	private Usuario administradorAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}
		Usuario usuario = usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException(
						"No se encontró el administrador autenticado."));
		if (usuario.getRol() != Rol.ADMIN) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}
		return usuario;
	}
}
