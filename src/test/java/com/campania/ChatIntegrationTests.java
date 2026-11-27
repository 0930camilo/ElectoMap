package com.campania;

import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.Evento;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.TipoDocumento;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.repository.AuditoriaRepository;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.EventoRepository;
import com.campania.repository.HistorialAsignacionRepository;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private CabeceraRepository cabeceraRepository;

	@Autowired
	private LiderRepository liderRepository;

	@Autowired
	private VotanteRepository votanteRepository;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private AuditoriaRepository auditoriaRepository;

	@Autowired
	private HistorialAsignacionRepository historialRepository;

	private Usuario administrador;

	@BeforeEach
	void prepararOrganizacion() {
		auditoriaRepository.deleteAll();
		historialRepository.deleteAll();
		eventoRepository.deleteAll();
		votanteRepository.deleteAll();
		liderRepository.deleteAll();
		cabeceraRepository.deleteAll();
		usuarioRepository.deleteAll();

		administrador = guardarUsuario("chat-admin", Rol.ADMIN);
		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Central");
		cabecera.setLatitud(new BigDecimal("9.2424320"));
		cabecera.setLongitud(new BigDecimal("-76.1373440"));
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabecera = cabeceraRepository.save(cabecera);

		Usuario usuarioLider = guardarUsuario("chat-leader", Rol.LIDER);
		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres("Líder");
		lider.setApellidos("Prueba");
		lider.setDocumento("CHAT-DOC");
		lider.setEstado(EstadoLider.ACTIVO);
		lider = liderRepository.save(lider);

		for (int index = 1; index <= 2; index++) {
			Votante votante = new Votante();
			votante.setTipoDocumento(TipoDocumento.CC);
			votante.setNumeroDocumento("CHAT-VOTANTE-" + index);
			votante.setNombres("Votante");
			votante.setApellidos("Prueba");
			votante.setMesaVotacion("1");
			votante.setLider(lider);
			votante.setAdministradorId(administrador.getId());
			votanteRepository.save(votante);
		}
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaElTotalDeSuOrganizacion() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos votantes tengo?\",\"administradorId\":999}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.respuesta").value("Tienes 2 votantes registrados."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaConteosDeCabecerasYLideres() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántas cabeceras tengo?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value("Tienes 1 cabecera registrada."));

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos líderes activos tengo?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value("Tienes 1 líder activo."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaVotantesDeUnaCabeceraEspecifica() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos votantes tiene la cabecera Central?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta")
						.value("La cabecera Central tiene 2 votantes registrados."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void chatReconoceSinonimosDeRegistrosYSedes() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuál es el número de personas inscritas en la sede Central?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(
						"La cabecera Central tiene 2 votantes registrados."));

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántas personas se incorporaron esta semana?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"votantes esta semana")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaVotantesDeUnLiderEspecifico() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos votantes tiene el líder Líder Prueba?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta")
						.value("El líder Líder Prueba tiene 2 votantes registrados."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaCabeceraConMasVotantes() throws Exception {
		crearCabeceraYLiderSinVotantes("Miramar", "Segundo", "Lider");

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué cabecera tiene más votantes?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(
						"La mayor cantidad de votantes la tienen: Central (2 votantes)."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaCabecerasConMasRegistrosSinDecirVotantes() throws Exception {
		crearCabeceraYLiderSinVotantes("Miramar", "Segundo", "Lider");

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué cabeceras tienen más registros actualmente?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(
						"La mayor cantidad de registros la tienen: Central (2 registros)."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaLiderConMasVotantes() throws Exception {
		crearCabeceraYLiderSinVotantes("Miramar", "Segundo", "Lider");

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué líder tiene más votantes?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(
						"La mayor cantidad de votantes la tienen: Líder Prueba (2 votantes)."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaRelacionEnAmbosSentidos() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué líderes tiene la cabecera Central?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta")
						.value("Líder Prueba está asignado a la cabecera Central."));

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿A qué cabecera pertenece el líder Líder Prueba?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value("Líder Prueba pertenece a la cabecera Central."));

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos líderes tiene la cabecera Central?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value("Central tiene 1 líder."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void chatReconocePreguntasNaturalesSobreResponsableDeSede() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Quién es responsable de la sede Central?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(
						"Líder Prueba está asignado a la cabecera Central."));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorPuedePreguntarPorNombreDelLiderSinDecirLider() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Líder Prueba está encargado a qué cabecera?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value("Líder Prueba pertenece a la cabecera Central."));
	}

	@Test
	@WithMockUser(username = "chat-leader", roles = "LIDER")
	void liderConsultaLaUbicacionDeSuCabecera() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Dónde está mi cabecera en el mapa?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta")
						.value("La cabecera Central está en 9.2424320, -76.1373440."));
	}

	@Test
	@WithMockUser(username = "chat-leader", roles = "LIDER")
	void liderSoloConsultaEventosDeSuOrganizacion() throws Exception {
		guardarEvento(administrador, "Evento de mi organización");
		guardarEvento(guardarUsuario("chat-otro-admin", Rol.ADMIN), "Evento de otra organización");

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuáles son mis próximos eventos?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Evento de mi organización")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("Evento de otra organización"))));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void chatReconoceAgendaComoConsultaDeEventos() throws Exception {
		guardarEvento(administrador, "Jornada comunitaria");
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué actividades aparecen en mi agenda?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Jornada comunitaria")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaResumenGeneralDelDatasetElectoral() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Quién ganó en las elecciones pasadas y cuál fue la diferencia?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"ganó consecervador con 8.180 votos")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"446 votos y 2.71 puntos porcentuales")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"una sola elección")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorPuedeUsarSinonimosParaConsultarDatosHistoricos() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué información de la votación anterior tienes?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"ganó consecervador con 8.180 votos")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaQueCabecerasActualesCoincidenConElDataset() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué cabeceras actuales coinciden con las del dataset?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"1 cabecera coincide con el dataset histórico")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Central: 2 registros; coincidencia por proximidad")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("Resultado histórico agregado"))));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaSoloCabecerasSinCoincidenciaHistorica() throws Exception {
		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Sin referencia");
		cabecera.setLatitud(new BigDecimal("0.0000000"));
		cabecera.setLongitud(new BigDecimal("0.0000000"));
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabeceraRepository.save(cabecera);

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué cabeceras actuales no tienen coincidencia histórica?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Sin Referencia")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"a menos de 5 km")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("Central"))))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("Tu organización tiene"))));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaCabecerasAsociadasPorProximidad() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué cabeceras se asociaron por proximidad con el dataset?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Central se asoció con Principal")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString("km de distancia")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("Resultado histórico agregado"))));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorComparaRegistrosPorProximidadCuandoElNombreNoCoincide() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos posibles votantes llevo frente al partido Liberal?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Para liberal")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"2 registros comparables frente a 3.077 votos históricos")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"coincidencia por proximidad")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorComparaPartidoHistoricoConRegistrosDeUnaCabecera() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"Compara mis registros con el histórico del partido conservador "
								+ "en la cabecera Central\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"En Central, el partido consecervador obtuvo históricamente 3.424 votos")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Actualmente tienes 2 registros comparables")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"asociación se hizo por proximidad")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.not(
						org.hamcrest.Matchers.containsString("En esas cabeceras hay"))));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void administradorConsultaResultadosDePartidoEnCabeceraDelDataset() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos votos obtuvo liberal en Principal?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"liberal obtuvo 3.077 votos")))
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"ganador histórico fue consecervador")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void chatReconoceErroresTipograficosDelNombreDelPartido() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos votos sacó conservedor en Principal?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"consecervador obtuvo 3.424 votos")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void chatReconocePronosticoComoPreguntaSobrePrediccionFutura() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué pronóstico hay para la próxima elección?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"no validar ni ofrecer una predicción fiable")));
	}

	@Test
	@WithMockUser(username = "chat-leader", roles = "LIDER")
	void liderPuedeConsultarHistoricoPeroNoCompararDatosDeTodaLaOrganizacion() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Quién ganó en la elección histórica?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"ganó consecervador")));

		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Cuántos posibles votantes tiene mi organización frente a Liberal?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"disponible solo para el administrador")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void consultaNoSoportadaExplicaLasOpcionesDisponibles() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\"¿Qué clima hará mañana?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.respuesta").value(org.hamcrest.Matchers.containsString(
						"Por ahora puedo consultar")));
	}

	@Test
	@WithMockUser(username = "chat-admin", roles = "ADMIN")
	void preguntaEsObligatoria() throws Exception {
		mockMvc.perform(post("/api/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mensaje\":\" \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	private Usuario guardarUsuario(String username, Rol rol) {
		Usuario usuario = new Usuario();
		usuario.setNombres("Usuario");
		usuario.setApellidos("Chat");
		usuario.setUsername(username);
		usuario.setPasswordHash("not-used-in-this-test");
		usuario.setRol(rol);
		usuario.setEstado(EstadoUsuario.ACTIVO);
		return usuarioRepository.save(usuario);
	}

	private void crearCabeceraYLiderSinVotantes(String nombreCabecera, String nombres, String apellidos) {
		Cabecera cabecera = new Cabecera();
		cabecera.setNombre(nombreCabecera);
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabecera = cabeceraRepository.save(cabecera);

		Usuario usuarioLider = guardarUsuario("chat-" + nombreCabecera.toLowerCase(), Rol.LIDER);
		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres(nombres);
		lider.setApellidos(apellidos);
		lider.setDocumento("DOC-" + nombreCabecera);
		lider.setEstado(EstadoLider.ACTIVO);
		liderRepository.save(lider);
	}

	private void guardarEvento(Usuario admin, String titulo) {
		Evento evento = new Evento();
		evento.setAdministrador(admin);
		evento.setTitulo(titulo);
		evento.setTipo("REUNION");
		evento.setFechaHora(LocalDateTime.now(ZoneId.of("America/Bogota")).plusDays(2));
		evento.setLugar("Casa comunal");
		eventoRepository.save(evento);
	}
}
