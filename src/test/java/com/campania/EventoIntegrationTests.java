package com.campania;

import com.campania.entity.AccionAuditoria;
import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.EstadoVotante;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.TipoDocumento;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.repository.AuditoriaRepository;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.ConfiguracionCorreoAdministradorRepository;
import com.campania.repository.EventoRepository;
import com.campania.repository.FraseLiderRepository;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import com.campania.service.EventoEmailService;
import com.campania.service.SmsService;
import com.campania.exception.EventoEmailException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EventoIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private EventoRepository eventoRepository;

	@Autowired
	private FraseLiderRepository fraseLiderRepository;

	@Autowired
	private ConfiguracionCorreoAdministradorRepository configuracionCorreoRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private CabeceraRepository cabeceraRepository;

	@Autowired
	private LiderRepository liderRepository;

	@Autowired
	private VotanteRepository votanteRepository;

	@Autowired
	private AuditoriaRepository auditoriaRepository;

	@MockitoBean
	private EventoEmailService eventoEmailService;

	@MockitoBean
	private SmsService smsService;

	private Long cabeceraId;
	private Long administradorId;

	@BeforeEach
	void prepararAdministrador() {
		eventoRepository.deleteAll();
		fraseLiderRepository.deleteAll();
		configuracionCorreoRepository.deleteAll();
		votanteRepository.deleteAll();
		liderRepository.deleteAll();
		cabeceraRepository.deleteAll();
		auditoriaRepository.deleteAll();
		usuarioRepository.findByUsername("event-admin-test").ifPresent(usuarioRepository::delete);
		usuarioRepository.findByUsername("lider-uno").ifPresent(usuarioRepository::delete);
		usuarioRepository.findByUsername("lider-dos").ifPresent(usuarioRepository::delete);
		usuarioRepository.findByUsername("lider-sin-correo").ifPresent(usuarioRepository::delete);

		Usuario administrador = new Usuario();
		administrador.setNombres("Admin");
		administrador.setApellidos("Eventos");
		administrador.setUsername("event-admin-test");
		administrador.setPasswordHash("not-used-in-this-test");
		administrador.setRol(Rol.ADMIN);
		administrador.setEstado(EstadoUsuario.ACTIVO);
		administrador.setEmail("aspirante@example.com");
		administrador = usuarioRepository.save(administrador);
		administradorId = administrador.getId();

		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Centro");
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabeceraId = cabeceraRepository.save(cabecera).getId();
		org.mockito.Mockito.reset(eventoEmailService);
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void administradorCreaYConsultaEvento() throws Exception {
		mockMvc.perform(post("/api/eventos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "titulo":"Reunión comunitaria",
								  "tipo":"REUNION",
								  "descripcion":"Encuentro con la comunidad",
								  "fechaHora":"2026-12-01T18:30:00",
								  "lugar":"Casa comunal"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.titulo").value("Reunión comunitaria"))
				.andExpect(jsonPath("$.data.tipo").value("REUNION"))
				.andExpect(jsonPath("$.data.fechaHora").value("2026-12-01T18:30:00"))
				.andExpect(jsonPath("$.data.administradorUsername").value("event-admin-test"));

		mockMvc.perform(get("/api/eventos?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].lugar").value("Casa comunal"));
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void administradorActualizaYEliminaSuEvento() throws Exception {
		Long eventoId = crearEvento();
		String eventoActualizado = """
				{
				  "titulo":"Asamblea actualizada",
				  "tipo":"ASAMBLEA",
				  "descripcion":"Nueva descripción",
				  "fechaHora":"2026-12-03T19:00:00",
				  "lugar":"Parque central"
				}
				""";

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.put("/api/eventos/{id}", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content(eventoActualizado))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.titulo").value("Asamblea actualizada"))
				.andExpect(jsonPath("$.data.tipo").value("ASAMBLEA"))
				.andExpect(jsonPath("$.data.lugar").value("Parque central"));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.delete("/api/eventos/{id}", eventoId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));

		mockMvc.perform(get("/api/eventos/{id}", eventoId))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "LIDER")
	void liderNoPuedeCrearEventos() throws Exception {
		mockMvc.perform(post("/api/eventos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "titulo":"Reunión comunitaria",
								  "tipo":"REUNION",
								  "fechaHora":"2026-12-01T18:30:00",
								  "lugar":"Casa comunal"
								}
								"""))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void crearEventoValidaCamposObligatorios() throws Exception {
		mockMvc.perform(post("/api/eventos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"titulo":" ","tipo":"REUNION","fechaHora":"2026-12-01T18:30:00","lugar":"Casa comunal"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void administradorEnviaEventoAUnoOMultiplesLideresSeleccionados() throws Exception {
		Long liderUno = crearLider("lider-uno", "uno@example.com");
		Long liderDos = crearLider("lider-dos", "dos@example.com");
		Long eventoId = crearEvento();
		configurarCorreo();

		mockMvc.perform(post("/api/eventos/{id}/enviar", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderUno + "," + liderDos + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.solicitados").value(2))
				.andExpect(jsonPath("$.data.enviados").value(2))
				.andExpect(jsonPath("$.data.lideresFallidos").isEmpty());

		verify(eventoEmailService, org.mockito.Mockito.times(2))
				.enviarInvitacion(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void informaLideresConFalloDeEnvioSinOcultarEnviosExitosos() throws Exception {
		Long liderUno = crearLider("lider-uno", "uno@example.com");
		Long liderDos = crearLider("lider-dos", "dos@example.com");
		Long eventoId = crearEvento();
		configurarCorreo();
		doThrow(new EventoEmailException(new IllegalStateException("SMTP no disponible")))
				.when(eventoEmailService).enviarInvitacion(
						org.mockito.ArgumentMatchers.argThat(lider -> lider.getId().equals(liderUno)),
						org.mockito.ArgumentMatchers.any());

		mockMvc.perform(post("/api/eventos/{id}/enviar", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderUno + "," + liderDos + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.solicitados").value(2))
				.andExpect(jsonPath("$.data.enviados").value(1))
				.andExpect(jsonPath("$.data.lideresFallidos[0]").value(liderUno));
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void administradorEnviaEventoPorSmsAUnoOMultiplesLideres() throws Exception {
		Long liderUno = crearLider("lider-sms-uno", "uno@example.com");
		Long liderDos = crearLider("lider-sms-dos", "dos@example.com");
		asignarTelefono(liderUno, "3137876062");
		asignarTelefono(liderDos, "+573001234567");
		Long eventoId = crearEvento();

		mockMvc.perform(post("/api/eventos/{id}/enviar-sms", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderUno + "," + liderDos + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value(
						"Resultado de solicitudes SMS aceptadas por el gateway; no confirma entrega al teléfono."))
				.andExpect(jsonPath("$.data.solicitados").value(2))
				.andExpect(jsonPath("$.data.enviados").value(2))
				.andExpect(jsonPath("$.data.lideresFallidos").isEmpty());

		org.mockito.ArgumentCaptor<String> telefonoCaptor =
				org.mockito.ArgumentCaptor.forClass(String.class);
		org.mockito.ArgumentCaptor<String> mensajeCaptor =
				org.mockito.ArgumentCaptor.forClass(String.class);
		verify(smsService, org.mockito.Mockito.times(2))
				.enviarMensaje(telefonoCaptor.capture(), mensajeCaptor.capture());
		org.junit.jupiter.api.Assertions.assertEquals(
				java.util.List.of("+573137876062", "+573001234567"), telefonoCaptor.getAllValues());
		org.junit.jupiter.api.Assertions.assertEquals(
				"Hola lider-sms-uno Prueba, te invitamos al evento. Fecha: 01/12/2026 18:30. "
						+ "Lugar: Casa comunal. Encuentro con la comunidad. Att. Admin Eventos",
				mensajeCaptor.getAllValues().get(0));
		org.junit.jupiter.api.Assertions.assertFalse(mensajeCaptor.getAllValues().get(0)
				.contains("Reunión comunitaria"));
		org.junit.jupiter.api.Assertions.assertFalse(mensajeCaptor.getAllValues().get(0)
				.contains("ElectoMap"));
		org.mockito.Mockito.verifyNoInteractions(eventoEmailService);
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void eventoUsaLaFrasePredeterminadaEnLosMensajesSms() throws Exception {
		String frase = "Juntos construimos futuro";
		mockMvc.perform(post("/api/frases")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"texto":"Juntos construimos futuro","activa":true,"predeterminada":true}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.texto").value(frase))
				.andExpect(jsonPath("$.data.predeterminada").value(true));

		Long liderId = crearLider("lider-frase-evento", "frase@example.com");
		asignarTelefono(liderId, "3137876062");
		Long eventoId = crearEvento();

		mockMvc.perform(post("/api/eventos/{id}/enviar-sms", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderId + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.enviados").value(1));

		org.mockito.ArgumentCaptor<String> mensajeCaptor =
				org.mockito.ArgumentCaptor.forClass(String.class);
		verify(smsService).enviarMensaje(org.mockito.ArgumentMatchers.eq("+573137876062"),
				mensajeCaptor.capture());
		org.junit.jupiter.api.Assertions.assertTrue(mensajeCaptor.getValue().endsWith(frase));
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void smsDeEventoInformaLiderSinTelefonoYContinuaConLosDemas() throws Exception {
		Long liderConTelefono = crearLider("lider-sms-con-telefono", "uno@example.com");
		Long liderSinTelefono = crearLider("lider-sms-sin-telefono", "dos@example.com");
		asignarTelefono(liderConTelefono, "3137876062");
		Long eventoId = crearEvento();

		mockMvc.perform(post("/api/eventos/{id}/enviar-sms", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderConTelefono + "," + liderSinTelefono + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.solicitados").value(2))
				.andExpect(jsonPath("$.data.enviados").value(1))
				.andExpect(jsonPath("$.data.lideresFallidos[0]").value(liderSinTelefono));

		verify(smsService).enviarMensaje(org.mockito.ArgumentMatchers.eq("+573137876062"),
				org.mockito.ArgumentMatchers.anyString());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void enviaSmsDelEventoASoloLosVotantesDeLideresSeleccionadosConConsentimiento() throws Exception {
		Long liderSeleccionado = crearLider("lider-sel-vot", "seleccionado@example.com");
		Long otroLider = crearLider("lider-otro-vot", "otro@example.com");
		crearVotante(liderSeleccionado, "Ana", "Pérez", "3137876062", true);
		crearVotante(liderSeleccionado, "Luis", "Sin consentimiento", "3001234567", false);
		crearVotante(liderSeleccionado, "Eva", "Sin teléfono", null, true);
		crearVotante(otroLider, "No", "Seleccionado", "3001234567", true);
		Long eventoId = crearEvento();

		mockMvc.perform(post("/api/eventos/{id}/enviar-sms-votantes", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderSeleccionado + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.lideresSeleccionados").value(1))
				.andExpect(jsonPath("$.data.votantesEncontrados").value(3))
				.andExpect(jsonPath("$.data.omitidosSinConsentimiento").value(1))
				.andExpect(jsonPath("$.data.omitidosSinTelefono").value(1))
				.andExpect(jsonPath("$.data.solicitados").value(1))
				.andExpect(jsonPath("$.data.enviados").value(1))
				.andExpect(jsonPath("$.data.votantesFallidos").isEmpty());

		org.mockito.ArgumentCaptor<String> mensajeCaptor =
				org.mockito.ArgumentCaptor.forClass(String.class);
		verify(smsService).enviarMensaje(
				org.mockito.ArgumentMatchers.eq("+573137876062"), mensajeCaptor.capture());
		org.junit.jupiter.api.Assertions.assertEquals(
				"Hola Ana Pérez, te invitamos al evento. Fecha: 01/12/2026 18:30. "
						+ "Lugar: Casa comunal. Encuentro con la comunidad. Att. Admin Eventos",
				mensajeCaptor.getValue());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void informaFalloDelGatewaySmsYSigueConLosDemasLideres() throws Exception {
		Long liderFallido = crearLider("lider-sms-fallido", "uno@example.com");
		Long liderExitoso = crearLider("lider-sms-exitoso", "dos@example.com");
		asignarTelefono(liderFallido, "3137876062");
		asignarTelefono(liderExitoso, "3001234567");
		Long eventoId = crearEvento();
		org.mockito.Mockito.doThrow(new IllegalStateException("Gateway no disponible"))
				.when(smsService).enviarMensaje(
						org.mockito.ArgumentMatchers.eq("+573137876062"),
						org.mockito.ArgumentMatchers.anyString());

		mockMvc.perform(post("/api/eventos/{id}/enviar-sms", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderFallido + "," + liderExitoso + "]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.solicitados").value(2))
				.andExpect(jsonPath("$.data.enviados").value(1))
				.andExpect(jsonPath("$.data.lideresFallidos[0]").value(liderFallido));

		verify(smsService, org.mockito.Mockito.times(2))
				.enviarMensaje(org.mockito.ArgumentMatchers.anyString(),
						org.mockito.ArgumentMatchers.anyString());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void noPermiteEnviarEventoASinCorreoNiLiderAjeno() throws Exception {
		Long liderSinCorreo = crearLider("lider-sin-correo", null);
		Long eventoId = crearEvento();

		mockMvc.perform(post("/api/eventos/{id}/enviar", eventoId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"liderIds\":[" + liderSinCorreo + "]}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));

		org.mockito.Mockito.verifyNoInteractions(eventoEmailService);
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void adminPuedeConsultarConfiguracionDeCorreoSinExponerLaClave() throws Exception {
		configurarCorreo();

		mockMvc.perform(get("/api/correo/configuracion"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.configurado").value(true))
				.andExpect(jsonPath("$.data.correoOrigen").value("aspirante@example.com"))
				.andExpect(jsonPath("$.data.claveAplicacion").doesNotExist());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void administradorPuedeActualizarLaClaveDeAplicacionSinExponerla() throws Exception {
		configurarCorreo();

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.put("/api/correo/configuracion/clave-aplicacion")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"claveAplicacion\":\"nueva clave\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.configurado").value(true))
				.andExpect(jsonPath("$.data.claveAplicacion").doesNotExist());

		org.junit.jupiter.api.Assertions.assertEquals("nuevaclave",
				configuracionCorreoRepository.findAll().get(0).getClaveAplicacion());
	}

	@Test
	@WithMockUser(username = "event-admin-test", roles = "ADMIN")
	void configuracionDeCorreoUsaCorreoDelPerfilYValoresPredeterminadosDeGmail() throws Exception {
		mockMvc.perform(get("/api/correo/configuracion"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.configurado").value(false))
				.andExpect(jsonPath("$.data.correoOrigen").value("aspirante@example.com"))
				.andExpect(jsonPath("$.data.smtpHost").value("smtp.gmail.com"))
				.andExpect(jsonPath("$.data.smtpPuerto").value(587))
				.andExpect(jsonPath("$.data.smtpUsuario").value("aspirante@example.com"))
				.andExpect(jsonPath("$.data.startTls").value(true))
				.andExpect(jsonPath("$.data.ssl").value(false));
	}

	private Long crearEvento() throws Exception {
		mockMvc.perform(post("/api/eventos")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "titulo":"Reunión comunitaria",
								  "tipo":"REUNION",
								  "descripcion":"Encuentro con la comunidad",
								  "fechaHora":"2026-12-01T18:30:00",
								  "lugar":"Casa comunal"
								}
								"""))
				.andExpect(status().isCreated());
		return eventoRepository.findAll().get(0).getId();
	}

	private void configurarCorreo() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.put("/api/correo/configuracion")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "claveAplicacion":"clave de prueba"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.correoOrigen").value("aspirante@example.com"))
				.andExpect(jsonPath("$.data.smtpHost").value("smtp.gmail.com"))
				.andExpect(jsonPath("$.data.smtpPuerto").value(587))
				.andExpect(jsonPath("$.data.smtpUsuario").value("aspirante@example.com"))
				.andExpect(jsonPath("$.data.claveAplicacion").doesNotExist());
		org.junit.jupiter.api.Assertions.assertEquals("clavedeprueba",
				configuracionCorreoRepository.findAll().get(0).getClaveAplicacion());
		org.junit.jupiter.api.Assertions.assertEquals("aspirante@example.com",
				usuarioRepository.findByUsername("event-admin-test").orElseThrow().getEmail());
	}

	private Long crearLider(String username, String email) {
		Usuario usuarioLider = new Usuario();
		usuarioLider.setNombres(username);
		usuarioLider.setApellidos("Prueba");
		usuarioLider.setUsername(username);
		usuarioLider.setPasswordHash("not-used-in-this-test");
		usuarioLider.setRol(Rol.LIDER);
		usuarioLider.setEstado(EstadoUsuario.ACTIVO);
		usuarioLider.setEmail(email);
		usuarioLider = usuarioRepository.save(usuarioLider);

		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabeceraRepository.findById(cabeceraId).orElseThrow());
		lider.setAdministradorId(administradorId);
		lider.setNombres(username);
		lider.setApellidos("Prueba");
		lider.setDocumento(username + "-doc");
		lider.setEmail(email);
		lider.setEstado(EstadoLider.ACTIVO);
		return liderRepository.save(lider).getId();
	}

	private void asignarTelefono(Long liderId, String telefono) {
		Lider lider = liderRepository.findById(liderId).orElseThrow();
		lider.setTelefono(telefono);
		liderRepository.save(lider);
	}

	private Long crearVotante(
			Long liderId,
			String nombres,
			String apellidos,
			String telefono,
			boolean aceptaSms
	) {
		Votante votante = new Votante();
		votante.setTipoDocumento(TipoDocumento.CC);
		votante.setNumeroDocumento("doc-" + nombres + "-" + apellidos);
		votante.setNombres(nombres);
		votante.setApellidos(apellidos);
		votante.setTelefono(telefono);
		votante.setAceptaSms(aceptaSms);
		votante.setEstado(EstadoVotante.INTERESADO);
		votante.setLider(liderRepository.findById(liderId).orElseThrow());
		votante.setAdministradorId(administradorId);
		return votanteRepository.save(votante).getId();
	}
}
