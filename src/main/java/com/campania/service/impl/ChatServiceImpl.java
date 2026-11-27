package com.campania.service.impl;

import com.campania.dto.chat.ChatResponse;
import com.campania.dto.cabecera.AvancePartidoDatasetResponse;
import com.campania.dto.cabecera.AvancePartidoCabeceraResponse;
import com.campania.dto.cabecera.CabeceraDatasetMapaResponse;
import com.campania.dto.cabecera.CabeceraCoberturaOrganizacionResponse;
import com.campania.dto.cabecera.AnalisisCoberturaCabecerasResponse;
import com.campania.dto.cabecera.ResumenGeneralDatasetMapaResponse;
import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.EventoRepository;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import com.campania.repository.chat.ChatEvento;
import com.campania.service.ChatService;
import com.campania.service.DatasetCabeceraMapaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.text.NumberFormat;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatServiceImpl implements ChatService {

	private static final ZoneId ZONA_CAMPANIA = ZoneId.of("America/Bogota");
	private static final DateTimeFormatter FORMATO_EVENTO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");
	private static final String PREGUNTAS_SOPORTADAS =
			"Por ahora puedo consultar votantes y registros, conteos de cabeceras o sedes "
					+ "y líderes o coordinadores, quién está a cargo de cada sede, "
					+ "ubicaciones y coordenadas, próximos eventos y resultados electorales históricos. "
					+ "También puedo comparar, para el administrador, registros agregados con "
					+ "el histórico por partido y cabecera.";

	private final UsuarioRepository usuarioRepository;
	private final LiderRepository liderRepository;
	private final CabeceraRepository cabeceraRepository;
	private final VotanteRepository votanteRepository;
	private final EventoRepository eventoRepository;
	private final DatasetCabeceraMapaService datasetCabeceraMapaService;

	@Override
	public ChatResponse responder(String mensaje) {
		Usuario usuario = usuarioAutenticado();
		String pregunta = normalizar(mensaje);

		if (esConsultaElectoral(pregunta)) {
			return new ChatResponse(responderConsultaElectoral(usuario, pregunta));
		}
		if (esConsultaDeEventos(pregunta)) {
			return new ChatResponse(responderEventos(usuario));
		}
		if (esConsultaDeMayorConteo(pregunta)
				&& mencionaRegistrosDePersonas(pregunta)) {
			if (mencionaCabecera(pregunta)) {
				return new ChatResponse(responderMayorConteoPorCabecera(
						usuario, mencionaRegistros(pregunta)));
			}
			if (mencionaLider(pregunta)) {
				return new ChatResponse(responderMayorConteoPorLider(
						usuario, mencionaRegistros(pregunta)));
			}
		}
		if (mencionaVotantes(pregunta) && mencionaLider(pregunta)) {
			return new ChatResponse(responderConteoVotantesPorLider(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) && mencionaRegistrosDePersonas(pregunta)) {
			return new ChatResponse(responderConteoVotantesPorCabecera(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) && esConsultaDeResponsableDeCabecera(pregunta)) {
			return new ChatResponse(responderRelacionCabeceraLider(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) && mencionaLider(pregunta)) {
			if (esPreguntaDeCantidad(pregunta)) {
				return new ChatResponse(responderConteoLideresDeCabecera(usuario, pregunta));
			}
			return new ChatResponse(responderRelacionCabeceraLider(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) && contieneAlguno(pregunta, "encargad",
				"a cargo", "responsable", "coordinador")) {
			return new ChatResponse(responderRelacionCabeceraLider(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) && contieneAlguno(pregunta, "quien", "quienes",
				"pertenece", "asignado", "asignada")) {
			return new ChatResponse(responderRelacionCabeceraLider(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) && esPreguntaDeCantidad(pregunta)) {
			return new ChatResponse(responderConteoCabeceras(usuario, pregunta));
		}
		if (mencionaLider(pregunta) && esPreguntaDeCantidad(pregunta)) {
			return new ChatResponse(responderConteoLideres(usuario, pregunta));
		}
		if (mencionaCabecera(pregunta) || contieneAlguno(pregunta,
				"ubicacion", "coordenada", "localizacion", "mapa")) {
			return new ChatResponse(responderUbicacion(usuario));
		}
		if (mencionaRegistrosDePersonas(pregunta) || contieneAlguno(pregunta,
				"cuantos tengo", "cuantas tengo", "cuanta gente", "cuantas personas")) {
			return new ChatResponse(responderConteoVotantes(usuario, pregunta));
		}
		return new ChatResponse("No entendí la consulta. " + PREGUNTAS_SOPORTADAS);
	}

	private boolean esConsultaElectoral(String pregunta) {
		return contieneAlguno(pregunta, "eleccion", "electoral", "historico", "historica",
				"dataset", "datos historicos", "datos de elecciones", "datos de la eleccion",
				"datos de las elecciones", "datos de votacion", "datos de las votaciones",
				"datos de la votacion", "resultados de elecciones", "resultados de la eleccion",
				"resultados de la votacion",
				"resultados de las votaciones", "informacion electoral",
				"informacion de elecciones", "informacion de la eleccion",
				"informacion de la votacion", "historial electoral",
				"coincidencia", "coinciden", "vinculada", "vinculadas",
				"asociada", "asociadas", "proximidad", "cercania", "cerca", "distancia",
				"partido", "ganador general", "resultados pasados", "votos pasados",
				"votaciones anteriores", "resultados anteriores", "elecciones anteriores",
				"datos electorales", "resultados de votacion", "resultados de elecciones anteriores",
				"posibles votantes", "cobertura electoral", "quien gano", "quien gano en",
				"quien obtuvo mas votos", "quien saco mas votos", "predic", "pronost",
				"resultados electorales", "votos por partido", "porcentaje por partido",
				"brecha electoral")
				|| (partidoMencionado(pregunta) != null
						&& contieneAlguno(pregunta, "voto", "votacion", "resultado", "gano",
								"historico", "compar", "contrasta", "coteja", "avance", "pronost",
								"saco", "obtuvo", "consiguio", "logro", "porcentaje"));
	}

	private String responderConsultaElectoral(Usuario usuario, String pregunta) {
		if (contieneAlguno(pregunta, "afiliacion", "afiliado", "preferencia de voto",
				"por quien vota", "registrados por partido", "votantes de cada partido")) {
			return "ElectoMap no registra afiliación ni preferencia de voto de las personas. "
					+ "Puedo comparar resultados históricos agregados con el total de registros "
					+ "de la organización, pero esos registros no se asignan a partidos.";
		}
		String partido = partidoMencionado(pregunta);
		if (pregunta.contains("mi partido") || pregunta.contains("partido al que pertenezco")) {
			return "El sistema no guarda la afiliación partidaria del administrador. "
					+ "Puedes elegir un partido para consultar la comparación histórica sin que esa "
					+ "selección se guarde en tu perfil.";
		}

		if (esConsultaCabecerasSinCoincidencia(pregunta)) {
			return responderCabecerasSinCoincidencia(usuario);
		}
		if (contieneAlguno(pregunta, "proximidad", "cercania", "cerca", "asociadas",
				"asociada", "vinculadas", "vinculada", "distancia")) {
			return responderCabecerasCoincidentesPorProximidad(usuario);
		}

		boolean comparacionOrganizacion = esComparacionConOrganizacion(pregunta);
		if (comparacionOrganizacion) {
			if (usuario.getRol() != Rol.ADMIN) {
				return "La comparación del dataset con los registros de la organización está disponible "
						+ "solo para el administrador.";
			}
			if (partido != null) {
				if (mencionaCabecera(pregunta) && !esComparacionGeneralPorCabeceras(pregunta)) {
					return responderAvanceHistoricoPartidoPorCabecera(pregunta, partido);
				}
				return responderAvanceHistoricoPartido(partido);
			}
			return responderAnalisisOrganizacion();
		}

		if (partido != null && (mencionaCabecera(pregunta)
				|| contieneNombreCabeceraHistorica(pregunta))) {
			return responderHistoricoDeCabecera(pregunta, partido);
		}
		if (contieneNombreCabeceraHistorica(pregunta)
				&& contieneAlguno(pregunta, "gano", "ganador", "resultado", "mas votos")) {
			return responderGanadorHistoricoCabecera(pregunta);
		}
		if (partido != null && (pregunta.contains("mas votado") || pregunta.contains("mayor votacion")
				|| pregunta.contains("mas votos") || pregunta.contains("ranking")
				|| pregunta.contains("lidera"))) {
			return responderRankingHistorico(partido);
		}
		if (contieneAlguno(pregunta, "predic", "pronostic", "proyecta",
				"prevision", "estimacion futura", "resultado futuro")) {
			return "Solo hay datos de una elección en el dataset. Puedo mostrar el resultado histórico "
					+ "y compararlo con registros organizativos agregados, pero no validar ni ofrecer "
					+ "una predicción fiable de la próxima elección.";
		}
		if (pregunta.contains("por cabecera") || pregunta.contains("por cada cabecera")
				|| pregunta.contains("todas las cabeceras") || pregunta.contains("lista de cabeceras")
				|| pregunta.contains("mapa electoral")) {
			return responderResultadosHistoricosPorCabecera();
		}
		return responderResumenHistorico(partido);
	}

	private String responderResumenHistorico(String partido) {
		ResumenGeneralDatasetMapaResponse resumen = datasetCabeceraMapaService.obtenerResumenGeneral();
		NumberFormat conteo = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
		if (partido != null) {
			var detalle = resumen.partidos().stream()
					.filter(item -> item.partido().equals(partido))
					.findFirst()
					.orElse(null);
			if (detalle == null) {
				return "No encontré ese partido en el dataset histórico.";
			}
			return "En el dataset histórico, " + detalle.partido() + " obtuvo "
					+ conteo.format(detalle.votos()) + " votos (" + detalle.porcentajeVotosValidos()
					+ "% de los votos válidos), con una diferencia de "
					+ conteo.format(detalle.diferenciaVotosContraGanador()) + " votos y "
					+ detalle.diferenciaPorcentualContraGanador()
					+ " puntos porcentuales frente al ganador histórico "
					+ resumen.partidoGanadorHistorico() + ". Es un resultado pasado, no una predicción.";
		}
		String resultados = resumen.partidos().stream()
				.map(item -> item.partido() + ": " + conteo.format(item.votos()) + " votos ("
						+ item.porcentajeVotosValidos() + "%)")
				.collect(Collectors.joining("; "));
		return "Resultado histórico agregado: ganó " + resumen.partidoGanadorHistorico()
				+ " con " + conteo.format(resumen.partidos().get(0).votos()) + " votos. "
				+ "La diferencia con el segundo lugar fue de "
				+ conteo.format(resumen.diferenciaVotosPrimerSegundo()) + " votos y "
				+ resumen.diferenciaPorcentualPrimerSegundo() + " puntos porcentuales. "
				+ resultados + ". El dataset contiene una sola elección; esto no permite "
				+ "validar una predicción futura.";
	}

	private String responderAvanceHistoricoPartido(String partido) {
		try {
			AvancePartidoDatasetResponse avance =
					datasetCabeceraMapaService.obtenerAvancePartidoAdministrador(partido);
			NumberFormat conteo = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
			String detalleCabeceras = avance.avancePorCabecera().stream()
					.map(cabecera -> cabecera.nombre() + ": " + conteo.format(
							cabecera.posiblesVotantesRegistrados()) + " registros comparables frente a "
							+ conteo.format(cabecera.votosHistoricosPartido()) + " votos históricos de "
							+ avance.partidoSeleccionado()
							+ (cabecera.metodoCoincidenciaHistorica().equals("COORDENADA_CERCANA")
									? " (coincidencia por proximidad, "
											+ cabecera.distanciaHistoricaKm() + " km)" : ""))
					.collect(Collectors.joining("; "));
			return "Para " + avance.partidoSeleccionado() + ", el histórico de las "
					+ avance.cabecerasComparables() + " cabeceras comparables suma "
					+ conteo.format(avance.votosHistoricosPartido()) + " votos ("
					+ avance.porcentajeHistoricoPartido() + "% de "
					+ conteo.format(avance.votosValidosHistoricosComparables())
					+ " votos válidos históricos). En esas cabeceras hay "
					+ conteo.format(avance.posiblesVotantesRegistradosComparables())
					+ " registros considerados posibles frente a "
					+ conteo.format(avance.registrosNoInteresadosComparables())
					+ " marcados NO_INTERESADO. Diferencia numérica contra la referencia: "
					+ conteo.format(avance.diferenciaContraReferenciaHistorica())
					+ "; avance aritmético: " + avance.avancePorcentualReferencia() + "%. "
					+ "Hay " + avance.cabecerasSinCoincidenciaHistorica()
					+ " cabeceras sin correspondencia histórica. " + detalleCabeceras + ". "
					+ avance.aclaracion();
		} catch (BusinessRuleException exception) {
			return exception.getMessage();
		}
	}

	private String responderAvanceHistoricoPartidoPorCabecera(String pregunta, String partido) {
		try {
			AnalisisCoberturaCabecerasResponse analisis =
					datasetCabeceraMapaService.obtenerAnalisisCoberturaAdministrador();
			List<CabeceraCoberturaOrganizacionResponse> cabecerasMencionadas =
					analisis.cabeceras().stream()
							.filter(cabecera -> pregunta.contains(normalizar(cabecera.nombre())))
							.toList();
			if (cabecerasMencionadas.isEmpty()) {
				return "No pude identificar la cabecera de tu organización. Indica su nombre completo, "
						+ "por ejemplo: «Compara mis registros con el histórico de conservador en la cabecera Central».";
			}
			if (cabecerasMencionadas.size() > 1) {
				return "La pregunta puede referirse a más de una cabecera: "
						+ cabecerasMencionadas.stream()
								.map(CabeceraCoberturaOrganizacionResponse::nombre)
								.collect(Collectors.joining(", "))
						+ ". Indica el nombre completo de una sola cabecera.";
			}

			CabeceraCoberturaOrganizacionResponse seleccionada = cabecerasMencionadas.get(0);
			if (seleccionada.metodoCoincidenciaHistorica() == null) {
				return "La cabecera " + capitalizarNombre(seleccionada.nombre())
						+ " todavía no tiene una correspondencia en los resultados históricos, "
						+ "así que no puedo compararla con el partido " + partido + ".";
			}

			AvancePartidoDatasetResponse avance =
					datasetCabeceraMapaService.obtenerAvancePartidoAdministrador(partido);
			AvancePartidoCabeceraResponse detalle = avance.avancePorCabecera().stream()
					.filter(cabecera -> cabecera.cabeceraId().equals(seleccionada.cabeceraId()))
					.findFirst()
					.orElse(null);
			if (detalle == null) {
				return "No encontré resultados históricos comparables para la cabecera "
						+ capitalizarNombre(seleccionada.nombre()) + ".";
			}

			NumberFormat conteo = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
			String coincidencia = switch (detalle.metodoCoincidenciaHistorica()) {
				case "NOMBRE_EXACTO" -> "La asociación se hizo por nombre.";
				case "COORDENADA_EXACTA" -> "La asociación se hizo por coordenadas prácticamente iguales.";
				case "COORDENADA_CERCANA" -> "La asociación se hizo por proximidad"
						+ (detalle.distanciaHistoricaKm() == null ? ""
								: " (" + detalle.distanciaHistoricaKm() + " km)");
				default -> "La cabecera quedó asociada con el resultado histórico.";
			};
			return "En " + capitalizarNombre(detalle.nombre()) + ", el partido " + avance.partidoSeleccionado()
					+ " obtuvo históricamente " + conteo.format(detalle.votosHistoricosPartido())
					+ " votos (" + detalle.porcentajeHistoricoPartido() + "%). Actualmente tienes "
					+ conteo.format(detalle.posiblesVotantesRegistrados()) + " registros comparables"
					+ (detalle.registrosNoInteresados() == 0 ? ""
							: " y " + conteo.format(detalle.registrosNoInteresados())
									+ " marcados como NO_INTERESADO")
					+ ". La diferencia frente a esa referencia es de "
					+ conteo.format(detalle.diferenciaContraReferenciaHistorica())
					+ " registros; el avance aritmético es "
					+ detalle.avancePorcentualReferencia() + "%. " + coincidencia + " "
					+ avance.aclaracion();
		} catch (BusinessRuleException exception) {
			return exception.getMessage();
		}
	}

	private String responderAnalisisOrganizacion() {
		try {
			AnalisisCoberturaCabecerasResponse analisis =
					datasetCabeceraMapaService.obtenerAnalisisCoberturaAdministrador();
			NumberFormat conteo = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
			String detalle = analisis.cabeceras().stream()
					.map(cabecera -> cabecera.nombre() + ": " + conteo.format(cabecera.votantesRegistrados())
							+ " registros; " + descripcionCoincidenciaCabecera(cabecera))
					.collect(Collectors.joining("; "));
			return "Tu organización tiene " + conteo.format(analisis.totalVotantesRegistrados())
					+ " registros vigentes en " + analisis.totalCabecerasAdministrador()
					+ " cabeceras; " + analisis.cabecerasConCoincidenciaHistorica()
					+ (analisis.cabecerasConCoincidenciaHistorica() == 1
							? " cabecera coincide" : " cabeceras coinciden")
					+ " con el dataset histórico y "
					+ analisis.cabecerasConCoordenadas() + " tienen coordenadas. "
					+ detalle + ". Recomendaciones: "
					+ String.join(" ", analisis.recomendacionesOperativas());
		} catch (BusinessRuleException exception) {
			return exception.getMessage();
		}
	}

	private boolean esConsultaCabecerasSinCoincidencia(String pregunta) {
		return contieneAlguno(pregunta, "sin coincidencia", "sin correspondencia",
				"no tienen coincidencia", "no tiene coincidencia", "no coinciden",
				"sin asociacion", "sin asociar", "no asociada", "no asociadas",
				"no vinculada", "no vinculadas", "sin vincular", "no se asociaron",
				"no se vincularon");
	}

	private String responderCabecerasSinCoincidencia(Usuario usuario) {
		if (usuario.getRol() != Rol.ADMIN) {
			return "La revisión de coincidencias de todas las cabeceras está disponible para el administrador.";
		}
		try {
			List<CabeceraCoberturaOrganizacionResponse> sinCoincidencia =
					datasetCabeceraMapaService.obtenerAnalisisCoberturaAdministrador().cabeceras().stream()
							.filter(cabecera -> cabecera.metodoCoincidenciaHistorica() == null)
							.toList();
			if (sinCoincidencia.isEmpty()) {
				return "¡Buenas noticias! Todas tus cabeceras están asociadas con una cabecera del dataset "
						+ "por nombre o por ubicación.";
			}
			String nombres = sinCoincidencia.stream()
					.map(cabecera -> capitalizarNombre(cabecera.nombre()))
					.collect(Collectors.joining(", "));
			String detalleUbicacion = sinCoincidencia.stream()
					.anyMatch(cabecera -> !cabecera.tieneCoordenadas())
							? " A las que no tienen ubicación registrada no puedo buscarlas por cercanía."
							: " No encontré una cabecera correspondiente por nombre ni a menos de 5 km.";
			return "Encontré " + sinCoincidencia.size()
					+ (sinCoincidencia.size() == 1
							? " cabecera sin coincidencia en el dataset: "
							: " cabeceras sin coincidencia en el dataset: ")
					+ nombres + "." + detalleUbicacion
					+ " Revisa el nombre o las coordenadas para poder asociarla.";
		} catch (BusinessRuleException exception) {
			return exception.getMessage();
		}
	}

	private String responderCabecerasCoincidentesPorProximidad(Usuario usuario) {
		if (usuario.getRol() != Rol.ADMIN) {
			return "La revisión de coincidencias de todas las cabeceras está disponible para el administrador.";
		}
		try {
			List<CabeceraCoberturaOrganizacionResponse> cercanas =
					datasetCabeceraMapaService.obtenerAnalisisCoberturaAdministrador().cabeceras().stream()
							.filter(cabecera -> "COORDENADA_CERCANA"
									.equals(cabecera.metodoCoincidenciaHistorica()))
							.toList();
			if (cercanas.isEmpty()) {
				return "No encontré cabeceras asociadas por proximidad. Las coincidencias actuales se hicieron "
						+ "por nombre o por coordenadas prácticamente iguales.";
			}
			String detalle = cercanas.stream()
					.map(cabecera -> capitalizarNombre(cabecera.nombre()) + " se asoció con "
							+ capitalizarNombre(cabecera.resultadoHistorico().nombre())
							+ (cabecera.distanciaHistoricaKm() == null ? ""
									: " (" + cabecera.distanciaHistoricaKm() + " km de distancia)"))
					.collect(Collectors.joining("; "));
			return "Encontré " + cercanas.size()
					+ (cercanas.size() == 1
							? " cabecera asociada por proximidad: "
							: " cabeceras asociadas por proximidad: ")
					+ detalle + ".";
		} catch (BusinessRuleException exception) {
			return exception.getMessage();
		}
	}

	private String capitalizarNombre(String nombre) {
		return java.util.Arrays.stream(nombre.trim().split("\\s+"))
				.map(palabra -> palabra.isEmpty() ? palabra
						: palabra.substring(0, 1).toUpperCase(Locale.forLanguageTag("es-CO"))
								+ palabra.substring(1))
				.collect(Collectors.joining(" "));
	}

	private String descripcionCoincidenciaCabecera(CabeceraCoberturaOrganizacionResponse cabecera) {
		if (!cabecera.tieneCoordenadas()) {
			return "sin coordenadas";
		}
		String metodo = cabecera.metodoCoincidenciaHistorica();
		if (metodo == null) {
			return "sin coincidencia histórica";
		}
		return switch (metodo) {
			case "NOMBRE_EXACTO" -> "coincidencia por nombre";
			case "COORDENADA_EXACTA" -> "coincidencia por coordenadas exactas";
			case "COORDENADA_CERCANA" -> "coincidencia por proximidad"
					+ (cabecera.distanciaHistoricaKm() == null ? ""
							: " (" + cabecera.distanciaHistoricaKm() + " km)");
			default -> "coincidencia histórica (" + metodo + ")";
		};
	}

	private String responderResultadosHistoricosPorCabecera() {
		NumberFormat conteo = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));
		return "Resultados históricos por cabecera (votos de la elección disponible): "
				+ datasetCabeceraMapaService.listarCabeceras().stream()
						.map(cabecera -> cabecera.nombre() + ": ganador "
								+ cabecera.partidoGanadorHistorico() + "; "
								+ cabecera.votosPorPartido().entrySet().stream()
										.map(entry -> entry.getKey() + " "
												+ conteo.format(entry.getValue()))
										.collect(Collectors.joining(", "))
								+ "; ubicación " + cabecera.latitud() + ", " + cabecera.longitud())
						.collect(Collectors.joining(". "))
				+ ". Son datos históricos, no predicciones.";
	}

	private String responderHistoricoDeCabecera(String pregunta, String partido) {
		List<CabeceraDatasetMapaResponse> coincidencias = datasetCabeceraMapaService.listarCabeceras().stream()
				.filter(cabecera -> pregunta.contains(normalizar(cabecera.nombre())))
				.toList();
		if (coincidencias.isEmpty()) {
			return responderRankingHistorico(partido);
		}
		if (coincidencias.size() > 1) {
			return "Encontré más de una cabecera posible en la pregunta. Indica el nombre completo.";
		}
		CabeceraDatasetMapaResponse cabecera = coincidencias.get(0);
		Integer votos = cabecera.votosPorPartido().get(partido);
		if (votos == null) {
			return "No hay votos registrados para " + partido + " en la cabecera "
					+ cabecera.nombre() + ".";
		}
		long total = cabecera.votosPorPartido().values().stream().mapToLong(Integer::longValue).sum();
		return "En la cabecera " + cabecera.nombre() + ", " + partido + " obtuvo "
				+ NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(votos)
				+ " votos (" + porcentaje(votos, total) + "% de los votos válidos). El ganador histórico fue "
				+ cabecera.partidoGanadorHistorico() + ".";
	}

	private String responderGanadorHistoricoCabecera(String pregunta) {
		List<CabeceraDatasetMapaResponse> coincidencias = datasetCabeceraMapaService.listarCabeceras().stream()
				.filter(cabecera -> pregunta.contains(normalizar(cabecera.nombre())))
				.toList();
		if (coincidencias.size() != 1) {
			return "No pude identificar una única cabecera del dataset. Indica el nombre completo.";
		}
		CabeceraDatasetMapaResponse cabecera = coincidencias.get(0);
		long totalVotos = cabecera.votosPorPartido().values().stream()
				.mapToLong(Integer::longValue)
				.sum();
		return "En la cabecera " + cabecera.nombre() + " ganó históricamente "
				+ cabecera.partidoGanadorHistorico() + " con "
				+ NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"))
						.format(cabecera.votosPorPartido().get(cabecera.partidoGanadorHistorico()))
				+ " votos (" + porcentaje(
						cabecera.votosPorPartido().get(cabecera.partidoGanadorHistorico()), totalVotos)
				+ "% de los votos válidos).";
	}

	private boolean contieneNombreCabeceraHistorica(String pregunta) {
		return datasetCabeceraMapaService.listarCabeceras().stream()
				.anyMatch(cabecera -> pregunta.contains(normalizar(cabecera.nombre())));
	}

	private String responderRankingHistorico(String partido) {
		List<CabeceraDatasetMapaResponse> ordenadas = datasetCabeceraMapaService.listarCabeceras().stream()
				.sorted(Comparator.comparingInt(
						(CabeceraDatasetMapaResponse cabecera) ->
								cabecera.votosPorPartido().getOrDefault(partido, 0)).reversed())
				.toList();
		if (ordenadas.isEmpty() || !ordenadas.get(0).votosPorPartido().containsKey(partido)) {
			return "No encontré ese partido en el dataset histórico.";
		}
		int votos = ordenadas.get(0).votosPorPartido().get(partido);
		List<String> lideres = ordenadas.stream()
				.filter(cabecera -> cabecera.votosPorPartido().getOrDefault(partido, 0) == votos)
				.map(CabeceraDatasetMapaResponse::nombre)
				.toList();
		return "La mayor votación histórica de " + partido + " fue en "
				+ String.join(", ", lideres) + " con "
				+ NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(votos)
				+ " votos.";
	}

	private String partidoMencionado(String pregunta) {
		if (contienePalabra(pregunta, "liberal") || contienePalabra(pregunta, "liberales")) {
			return "liberal";
		}
		if (contieneAlgunaPalabra(pregunta, "conservador", "conservadores", "conservedor",
				"conservedaorl", "consecervador", "consecervadores")) {
			return "consecervador";
		}
		if (contienePalabra(pregunta, "independiente") || contienePalabra(pregunta, "independientes")) {
			return "independiente";
		}
		return null;
	}

	private boolean contieneAlgunaPalabra(String texto, String... palabras) {
		for (String palabra : palabras) {
			if (contienePalabra(texto, palabra)) {
				return true;
			}
		}
		return false;
	}

	private boolean contienePalabra(String texto, String palabra) {
		for (String token : texto.split("\\s+")) {
			if (token.equals(palabra)) {
				return true;
			}
		}
		return false;
	}

	private boolean esComparacionConOrganizacion(String pregunta) {
		return contieneAlguno(pregunta, "mi organizacion", "mis registros", "mis votantes",
				"posibles votantes", "registros registrados", "registrados", "cuanto llevo",
				"cuantos llevo", "cuanto me falta", "avance", "alcanzar", "alcanzaria",
				"igualar", "compar", "contrasta", "coteja", "mis registros actuales",
				"mi organizacion", "mi sede", "mis sedes", "mis cabeceras",
				"mis datos", "mis cifras", "recomendacion", "cobertura",
				"coincidencia", "coincide", "coinciden", "en mi organizacion");
	}

	private boolean esComparacionGeneralPorCabeceras(String pregunta) {
		return contieneAlguno(pregunta, "por cabeceras", "por cada cabecera",
				"todas las cabeceras", "cada una de las cabeceras", "por sedes",
				"por cada sede", "todas las sedes");
	}

	private boolean contieneAlguno(String texto, String... expresiones) {
		for (String expresion : expresiones) {
			if (texto.contains(expresion)) {
				return true;
			}
		}
		return false;
	}

	private boolean mencionaCabecera(String pregunta) {
		return contieneAlguno(pregunta, "cabecera", "sede");
	}

	private boolean mencionaLider(String pregunta) {
		return contieneAlguno(pregunta, "lider", "coordinador", "dirigente", "delegado");
	}

	private boolean mencionaVotantes(String pregunta) {
		return pregunta.contains("votante");
	}

	private boolean mencionaRegistros(String pregunta) {
		return contieneAlguno(pregunta, "registro", "registr", "inscrit", "inscrib",
				"censad", "incorpor", "persona registrada", "persona inscrita");
	}

	private boolean mencionaRegistrosDePersonas(String pregunta) {
		return mencionaVotantes(pregunta)
				|| mencionaRegistros(pregunta)
				|| contieneAlguno(pregunta, "personas", "gente", "contactos", "ciudadano");
	}

	private boolean esPreguntaDeCantidad(String pregunta) {
		return contieneAlguno(pregunta, "cuanto", "cuantos", "cuanta", "cuantas", "cantidad",
				"numero de", "total", "cuenta", "contar", "hay", "existen", "existe");
	}

	private boolean esConsultaDeEventos(String pregunta) {
		return contieneAlguno(pregunta, "evento", "reunion", "actividad", "agenda",
				"encuentro", "convocatoria", "jornada", "calendario",
				"programacion", "cita");
	}

	private boolean esConsultaDeResponsableDeCabecera(String pregunta) {
		return mencionaCabecera(pregunta)
				&& pregunta.matches("^(quien|quienes|que lider|que coordinador)\\b.*")
				&& contieneAlguno(pregunta, "encargad", "a cargo", "responsable", "coordinador");
	}

	private boolean esEstadoInactivo(String pregunta) {
		return contieneAlguno(pregunta, "inactiv", "desactiv", "no activa", "no activo");
	}

	private boolean esEstadoActivo(String pregunta) {
		return !esEstadoInactivo(pregunta)
				&& contieneAlguno(pregunta, "activ", "habilitada", "habilitado", "vigente");
	}

	private String textoDespuesDeCabecera(String pregunta) {
		return textoDespuesDe(pregunta, pregunta.lastIndexOf("sede") > pregunta.lastIndexOf("cabecera")
				? "sede" : "cabecera");
	}

	private String textoDespuesDeLider(String pregunta) {
		String referencia = List.of("lider", "coordinador", "dirigente",
				"delegado", "responsable", "encargado").stream()
				.filter(pregunta::contains)
				.max(Comparator.comparingInt(pregunta::lastIndexOf))
				.orElse("lider");
		return textoDespuesDe(pregunta, referencia);
	}

	private java.math.BigDecimal porcentaje(long valor, long total) {
		if (total == 0) {
			return java.math.BigDecimal.ZERO;
		}
		return java.math.BigDecimal.valueOf(valor)
				.multiply(java.math.BigDecimal.valueOf(100))
				.divide(java.math.BigDecimal.valueOf(total), 2, java.math.RoundingMode.HALF_UP);
	}

	private boolean esConsultaDeMayorConteo(String pregunta) {
		return contieneAlguno(pregunta, "mas", "mayor", "ranking", "encabeza",
				"lidera", "mas numerosa", "mas numerosos", "top");
	}

	private String responderMayorConteoPorCabecera(Usuario usuario, boolean registros) {
		if (usuario.getRol() != Rol.ADMIN) {
			return "La comparación de votantes entre cabeceras está disponible para el administrador.";
		}
		List<VotanteRepository.GrupoTotal> conteos =
				votanteRepository.contarPorCabeceraDeAdministrador(usuario.getUsername());
		return describirMayorConteo(conteos, "cabecera", registros ? "registro" : "votante");
	}

	private String responderMayorConteoPorLider(Usuario usuario, boolean registros) {
		if (usuario.getRol() != Rol.ADMIN) {
			return "La comparación de votantes entre líderes está disponible para el administrador.";
		}
		List<VotanteRepository.GrupoTotal> conteos =
				votanteRepository.contarPorLiderDeAdministrador(usuario.getUsername());
		return describirMayorConteo(conteos, "líder", registros ? "registro" : "votante");
	}

	private String describirMayorConteo(List<VotanteRepository.GrupoTotal> conteos, String tipo) {
		return describirMayorConteo(conteos, tipo, "votante");
	}

	private String describirMayorConteo(
			List<VotanteRepository.GrupoTotal> conteos, String tipo, String unidad) {
		if (conteos.isEmpty()) {
			return "No hay " + (tipo.equals("líder") ? "líderes" : "cabeceras") + " registrados.";
		}
		long maximo = conteos.get(0).getTotal();
		String entidades = conteos.stream()
				.filter(conteo -> conteo.getTotal() == maximo)
				.map(conteo -> conteo.getNombre() + " (" + conteo.getTotal()
						+ (conteo.getTotal() == 1 ? " " + unidad + ")" : " " + unidad + "s)"))
				.collect(Collectors.joining(", "));
		String plural = tipo.equals("líder") ? "líderes" : "cabeceras";
		String medida = unidad.equals("registro") ? "registros" : "votantes";
		return (maximo == 0 ? "Todas tus " + plural + " tienen la mayor cantidad, con 0 " + medida + ": "
				: "La mayor cantidad de " + medida + " la tienen: ") + entidades + ".";
	}

	private String responderConteoVotantesPorLider(Usuario usuario, String pregunta) {
		if (usuario.getRol() != Rol.ADMIN) {
			return "La consulta de votantes por líder está disponible para el administrador.";
		}
		String nombreLider = textoDespuesDeLider(pregunta);
		if (nombreLider.isBlank()) {
			return "Indica el nombre del líder. Ejemplo: ¿Cuántos votantes tiene el líder Adis Velásquez?";
		}
		List<Lider> lideresOrganizacion =
				liderRepository.findAllByCabecera_Usuario_Username(usuario.getUsername());
		List<Lider> coincidenciasExactas = lideresOrganizacion.stream()
				.filter(lider -> normalizar(lider.getNombres() + " " + lider.getApellidos()).equals(nombreLider))
				.toList();
		List<Lider> lideres = coincidenciasExactas.isEmpty()
				? lideresOrganizacion.stream()
						.filter(lider -> normalizar(lider.getNombres() + " " + lider.getApellidos())
								.contains(nombreLider))
						.toList()
				: coincidenciasExactas;
		if (lideres.isEmpty()) {
			return "No encontré un líder llamado " + nombreLider + " en tu organización.";
		}
		if (lideres.size() > 1) {
			return "Encontré varios líderes con ese nombre. Escribe el nombre completo para precisar la consulta.";
		}
		Lider lider = lideres.get(0);
		long total = votanteRepository.contarVigentes(lider.getId());
		return "El líder " + lider.getNombres() + " " + lider.getApellidos() + " tiene " + total
				+ (total == 1 ? " votante registrado." : " votantes registrados.");
	}

	private String responderConteoVotantesPorCabecera(Usuario usuario, String pregunta) {
		List<Cabecera> cabeceras;
		if (usuario.getRol() == Rol.LIDER) {
			Cabecera cabecera = liderAutenticadoSiAplica(usuario).getCabecera();
			String nombreSolicitado = textoDespuesDeCabecera(pregunta);
			if (!nombreSolicitado.isBlank()
					&& !normalizar(cabecera.getNombre()).contains(nombreSolicitado)) {
				return "Solo puedo consultar los votantes de tu cabecera asignada: "
						+ cabecera.getNombre() + ".";
			}
			cabeceras = List.of(cabecera);
		} else {
			String nombreCabecera = textoDespuesDeCabecera(pregunta);
			if (nombreCabecera.isBlank()) {
				return "Indica el nombre de la cabecera. Ejemplo: ¿Cuántos votantes tiene la cabecera Miramar?";
			}
			List<Cabecera> cabecerasOrganizacion =
					cabeceraRepository.findAllByUsuario_Username(usuario.getUsername());
			List<Cabecera> coincidenciasExactas = cabecerasOrganizacion.stream()
					.filter(cabecera -> normalizar(cabecera.getNombre()).equals(nombreCabecera))
					.toList();
			cabeceras = coincidenciasExactas.isEmpty()
					? cabecerasOrganizacion.stream()
							.filter(cabecera -> normalizar(cabecera.getNombre()).contains(nombreCabecera))
							.toList()
					: coincidenciasExactas;
		}

		if (cabeceras.isEmpty()) {
			return "No encontré una cabecera con ese nombre en tu organización.";
		}
		if (cabeceras.size() > 1) {
			return "Encontré varias cabeceras con ese nombre: "
					+ cabeceras.stream().map(Cabecera::getNombre).collect(Collectors.joining(", "))
					+ ". Escribe el nombre completo para precisar la consulta.";
		}

		Cabecera cabecera = cabeceras.get(0);
		long total = votanteRepository.contarVigentesPorCabecera(cabecera.getId());
		return "La cabecera " + cabecera.getNombre() + " tiene " + total
				+ (total == 1 ? " votante registrado." : " votantes registrados.");
	}

	private String responderConteoCabeceras(Usuario usuario, String pregunta) {
		if (usuario.getRol() == Rol.LIDER) {
			return "Los conteos de cabeceras de la organización están disponibles para el administrador.";
		}
		String username = usuario.getUsername();
		if (esEstadoInactivo(pregunta)) {
			long total = cabeceraRepository.countByUsuario_UsernameAndEstado(username, EstadoCabecera.INACTIVA);
			return "Tienes " + total + (total == 1 ? " cabecera inactiva." : " cabeceras inactivas.");
		}
		if (esEstadoActivo(pregunta)) {
			long total = cabeceraRepository.countByUsuario_UsernameAndEstado(username, EstadoCabecera.ACTIVA);
			return "Tienes " + total + (total == 1 ? " cabecera activa." : " cabeceras activas.");
		}
		long total = cabeceraRepository.countByUsuario_Username(username);
		return "Tienes " + total + (total == 1 ? " cabecera registrada." : " cabeceras registradas.");
	}

	private String responderConteoLideres(Usuario usuario, String pregunta) {
		if (usuario.getRol() == Rol.LIDER) {
			return "Los conteos de líderes de la organización están disponibles para el administrador.";
		}
		String username = usuario.getUsername();
		if (esEstadoInactivo(pregunta)) {
			long total = liderRepository.countByCabecera_Usuario_UsernameAndEstadoNot(username, EstadoLider.ACTIVO);
			return "Tienes " + total + (total == 1 ? " líder inactivo." : " líderes inactivos.");
		}
		if (esEstadoActivo(pregunta)) {
			long total = liderRepository.countByCabecera_Usuario_UsernameAndEstado(username, EstadoLider.ACTIVO);
			return "Tienes " + total + (total == 1 ? " líder activo." : " líderes activos.");
		}
		long total = liderRepository.countByCabecera_Usuario_Username(username);
		return "Tienes " + total + (total == 1 ? " líder registrado." : " líderes registrados.");
	}

	private String responderConteoLideresDeCabecera(Usuario usuario, String pregunta) {
		if (usuario.getRol() != Rol.ADMIN) {
			return "Los conteos de líderes por cabecera están disponibles para el administrador.";
		}
		String nombreCabecera = textoDespuesDeCabecera(pregunta);
		if (nombreCabecera.isBlank()) {
			return "Indica el nombre de la cabecera. Ejemplo: ¿Cuántos líderes tiene la cabecera Centro?";
		}
		List<Cabecera> cabeceras = cabeceraRepository.findAllByUsuario_Username(usuario.getUsername()).stream()
				.filter(cabecera -> normalizar(cabecera.getNombre()).contains(nombreCabecera))
				.toList();
		if (cabeceras.isEmpty()) {
			return "No encontré una cabecera llamada " + nombreCabecera + " en tu organización.";
		}
		long total = cabeceras.stream()
				.mapToLong(cabecera -> esEstadoInactivo(pregunta)
						? liderRepository.countByCabecera_Id(cabecera.getId())
								- liderRepository.countByCabecera_IdAndEstado(cabecera.getId(), EstadoLider.ACTIVO)
						: esEstadoActivo(pregunta)
								? liderRepository.countByCabecera_IdAndEstado(cabecera.getId(), EstadoLider.ACTIVO)
								: liderRepository.countByCabecera_Id(cabecera.getId()))
				.sum();
		String estado = esEstadoInactivo(pregunta) ? " inactivos"
				: esEstadoActivo(pregunta) ? " activos" : "";
		String nombre = cabeceras.stream().map(Cabecera::getNombre).distinct().collect(Collectors.joining(", "));
		return nombre + (cabeceras.size() == 1 ? " tiene " : " tienen ") + total
				+ (total == 1 ? " líder" : " líderes") + estado + ".";
	}

	private String responderRelacionCabeceraLider(Usuario usuario, String pregunta) {
		if (usuario.getRol() == Rol.LIDER) {
			return "Las consultas de relaciones entre cabeceras y líderes de la organización "
					+ "están disponibles para el administrador.";
		}
		String username = usuario.getUsername();
		if (esConsultaDeResponsableDeCabecera(pregunta)) {
			return buscarLideresDeCabecera(username, pregunta);
		}
		if (pregunta.contains("encargad") || pregunta.contains("a cargo")
				|| pregunta.contains("responsable") || pregunta.contains("coordinador")) {
			return buscarCabeceraDeLider(username, pregunta, textoAntesDeReferenciaCabecera(pregunta));
		}
		if (pregunta.matches(".*\\b(a que (cabecera|sede)|que (cabecera|sede))\\b.*")
				|| pregunta.matches(".*\\bpertenece el lider\\b.*")
				|| pregunta.matches(".*\\bpertenece el coordinador\\b.*")
				|| pregunta.matches(".*\\bque (cabecera|sede) tiene el (lider|coordinador)\\b.*")
				|| pregunta.matches(".*\\bdonde esta el (lider|coordinador)\\b.*")) {
			return buscarCabeceraDeLider(username, pregunta, textoDespuesDeLider(pregunta));
		}
		return buscarLideresDeCabecera(username, pregunta);
	}

	private String buscarCabeceraDeLider(String username, String pregunta, String nombreLider) {
		if (nombreLider.isBlank()) {
			return "Indica el nombre del líder. Ejemplo: ¿A qué cabecera está asignado Camilo Pérez?";
		}
		List<Lider> lideres = liderRepository.findAllByCabecera_Usuario_Username(username).stream()
				.filter(lider -> normalizar(lider.getNombres() + " " + lider.getApellidos())
						.contains(nombreLider))
				.toList();
		if (lideres.isEmpty()) {
			return "No encontré un líder llamado " + nombreLider + " en tu organización.";
		}
		return lideres.stream()
				.map(lider -> lider.getNombres() + " " + lider.getApellidos()
						+ " pertenece a la cabecera " + lider.getCabecera().getNombre() + ".")
				.distinct()
				.collect(Collectors.joining("\n"));
	}

	private String textoAntesDeReferenciaCabecera(String pregunta) {
		int fin = pregunta.length();
		for (String referencia : List.of(" esta encargada", " esta encargado", " encargada",
				" encargado", " a cargo", " responsable", " pertenece")) {
			int indice = pregunta.indexOf(referencia);
			if (indice >= 0) {
				fin = Math.min(fin, indice);
			}
		}
		return pregunta.substring(0, fin)
				.replaceAll("^(quien es|quien|donde esta|donde|el lider|la lider|lider|el coordinador|coordinador)\\s+", "")
				.replaceAll("\\s+(esta|es|se encuentra)$", "")
				.trim();
	}

	private String buscarLideresDeCabecera(String username, String pregunta) {
		String nombreCabecera = textoDespuesDeCabecera(pregunta);
		if (nombreCabecera.isBlank()) {
			return "Indica el nombre de la cabecera. Ejemplo: ¿Qué líderes tiene la cabecera Centro?";
		}
		List<Cabecera> cabeceras = cabeceraRepository.findAllByUsuario_Username(username).stream()
				.filter(cabecera -> normalizar(cabecera.getNombre()).contains(nombreCabecera))
				.toList();
		if (cabeceras.isEmpty()) {
			return "No encontré una cabecera llamada " + nombreCabecera + " en tu organización.";
		}
		List<Lider> lideres = liderRepository.findAllByCabecera_Usuario_Username(username).stream()
				.filter(lider -> normalizar(lider.getCabecera().getNombre()).contains(nombreCabecera))
				.toList();
		if (lideres.isEmpty()) {
			return "La cabecera " + cabeceras.stream().map(Cabecera::getNombre).distinct()
					.collect(Collectors.joining(", ")) + " no tiene líderes registrados.";
		}
		return lideres.stream()
				.map(lider -> lider.getNombres() + " " + lider.getApellidos()
						+ " está asignado a la cabecera " + lider.getCabecera().getNombre() + ".")
				.distinct()
				.collect(Collectors.joining("\n"));
	}

	private String textoDespuesDe(String pregunta, String palabraClave) {
		int inicio = pregunta.lastIndexOf(palabraClave) + palabraClave.length();
		return pregunta.substring(inicio)
				.replaceAll("^(\\s*(de|la|el|los|las|es|esta|asignado|asignada|pertenece|a)\\s+)+", "")
				.replaceAll("\\b(en mi organizacion|de mi organizacion)\\b.*$", "")
				.trim();
	}

	private String responderConteoVotantes(Usuario usuario, String pregunta) {
		Lider lider = liderAutenticadoSiAplica(usuario);
		LocalDate hoy = LocalDate.now(ZONA_CAMPANIA);
		if (contieneAlguno(pregunta, "hoy", "dia de hoy", "durante el dia", "este dia")) {
			return "Se registraron " + contarDesde(usuario, lider, hoy.atStartOfDay())
					+ " votantes hoy.";
		}
		if (contieneAlguno(pregunta, "semana", "ultimos siete dias", "ultimos 7 dias",
				"esta semana", "durante la semana")) {
			return "Se registraron " + contarDesde(usuario, lider,
					hoy.with(DayOfWeek.MONDAY).atStartOfDay()) + " votantes esta semana.";
		}
		if (contieneAlguno(pregunta, "mes", "ultimos treinta dias", "ultimos 30 dias", "este mes")) {
			return "Se registraron " + contarDesde(usuario, lider,
					hoy.withDayOfMonth(1).atStartOfDay()) + " votantes este mes.";
		}
		long total = lider == null
				? votanteRepository.contarVigentesDeAdministrador(usuario.getUsername())
				: votanteRepository.contarVigentes(lider.getId());
		return "Tienes " + total + " votantes registrados.";
	}

	private long contarDesde(Usuario usuario, Lider lider, LocalDateTime desde) {
		return lider == null
				? votanteRepository.contarCreadosDesdeDeAdministrador(desde, usuario.getUsername())
				: votanteRepository.contarCreadosDesde(desde, lider.getId());
	}

	private String responderUbicacion(Usuario usuario) {
		if (usuario.getRol() == Rol.LIDER) {
			Lider lider = liderAutenticadoSiAplica(usuario);
			return describirCabecera(lider.getCabecera());
		}

		var pagina = cabeceraRepository.findAllByUsuario_Username(
				usuario.getUsername(), PageRequest.of(0, 50));
		List<Cabecera> cabeceras = pagina.getContent();
		if (cabeceras.isEmpty()) {
			return "No tienes cabeceras registradas.";
		}
		String respuesta = cabeceras.stream()
				.map(this::describirCabecera)
				.collect(Collectors.joining("\n"));
		return pagina.getTotalElements() > cabeceras.size()
				? "Mostrando las primeras " + cabeceras.size() + " de " + pagina.getTotalElements()
						+ " cabeceras:\n" + respuesta
				: respuesta;
	}

	private String describirCabecera(Cabecera cabecera) {
		if (cabecera.getLatitud() == null || cabecera.getLongitud() == null) {
			return "La cabecera " + cabecera.getNombre() + " todavía no tiene coordenadas registradas.";
		}
		return "La cabecera " + cabecera.getNombre() + " está en "
				+ cabecera.getLatitud().toPlainString() + ", "
				+ cabecera.getLongitud().toPlainString() + ".";
	}

	private String responderEventos(Usuario usuario) {
		Lider lider = liderAutenticadoSiAplica(usuario);
		Long administradorId = lider == null ? usuario.getId() : lider.getAdministradorId();
		List<ChatEvento> eventos = eventoRepository
				.findTop5ByAdministrador_IdAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(
						administradorId, LocalDateTime.now(ZONA_CAMPANIA));
		if (eventos.isEmpty()) {
			return "No hay eventos próximos registrados.";
		}
		return "Próximos eventos:\n" + eventos.stream()
				.map(evento -> "- " + evento.getTitulo() + " (" + evento.getTipo() + "), "
						+ evento.getFechaHora().format(FORMATO_EVENTO) + ", en " + evento.getLugar())
				.collect(Collectors.joining("\n"));
	}

	private Usuario usuarioAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()) {
			throw new AccessDeniedException("Se requiere un usuario autenticado.");
		}
		Usuario usuario = usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario autenticado."));
		if (usuario.getRol() != Rol.ADMIN && usuario.getRol() != Rol.LIDER) {
			throw new BusinessRuleException("El rol no tiene acceso al asistente.");
		}
		return usuario;
	}

	private Lider liderAutenticadoSiAplica(Usuario usuario) {
		if (usuario.getRol() != Rol.LIDER) {
			return null;
		}
		return liderRepository.findByUsuario_Id(usuario.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el líder asociado al usuario."));
	}

	private String normalizar(String texto) {
		return Normalizer.normalize(texto, Normalizer.Form.NFD)
				.replaceAll("\\p{M}", "")
				.replaceAll("[^\\p{L}\\p{N}\\s]", " ")
				.toLowerCase(Locale.ROOT)
				.trim();
	}
}
