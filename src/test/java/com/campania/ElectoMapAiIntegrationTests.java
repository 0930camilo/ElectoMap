package com.campania;

import com.campania.ai.entity.ChatConversation;
import com.campania.ai.repository.AiReportRepository;
import com.campania.ai.repository.ChatConversationRepository;
import com.campania.ai.repository.ChatMessageRepository;
import com.campania.ai.service.AiDataService;
import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.TipoDocumento;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.repository.CabeceraRepository;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.ai.google.genai.api-key=electomap-ai-disabled")
class ElectoMapAiIntegrationTests {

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
	private ChatConversationRepository conversationRepository;
	@Autowired
	private ChatMessageRepository messageRepository;
	@Autowired
	private AiReportRepository reportRepository;
	@Autowired
	private AiDataService aiDataService;

	private Usuario administrador;

	@BeforeEach
	void prepararDatos() {
		messageRepository.deleteAll();
		conversationRepository.deleteAll();
		reportRepository.deleteAll();
		votanteRepository.deleteAll();
		liderRepository.deleteAll();
		cabeceraRepository.deleteAll();
		usuarioRepository.deleteAll();

		administrador = guardarUsuario("ai-admin", Rol.ADMIN);
		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Central AI");
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabecera = cabeceraRepository.save(cabecera);

		Usuario cuentaLider = guardarUsuario("ai-leader", Rol.LIDER);
		Lider lider = new Lider();
		lider.setUsuario(cuentaLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres("Lider");
		lider.setApellidos("Prueba");
		lider.setDocumento("AI-DOC");
		lider.setEstado(EstadoLider.ACTIVO);
		lider = liderRepository.save(lider);

		guardarVotante(lider, "101", "Centro", "Escuela 1");
		guardarVotante(lider, "102", "Centro", "Escuela 1");
	}

	@Test
	@WithMockUser(username = "ai-admin", roles = "ADMIN")
	void graficoUsaSoloConteosRegistradosYDevuelveDatosChartJs() throws Exception {
		assertEquals(java.util.List.of("Escuela 1"), aiDataService.consultarPuestos("Centro"));
		mockMvc.perform(get("/api/ai/charts/municipio/Centro"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.type").value("BAR"))
				.andExpect(jsonPath("$.data.datasets[0].data[0]").value(2))
				.andExpect(jsonPath("$.data.datasets[0].data[1]").value(1))
				.andExpect(jsonPath("$.data.datasets[0].data[2]").value(2));
	}

	@Test
	@WithMockUser(username = "ai-leader", roles = "LIDER")
	void liderSoloVeSusRegistrosAunqueOtroLiderCompartaMunicipio() throws Exception {
		Cabecera cabecera = cabeceraRepository.findAll().get(0);
		Usuario otraCuenta = guardarUsuario("ai-second-leader", Rol.LIDER);
		Lider otroLider = new Lider();
		otroLider.setUsuario(otraCuenta);
		otroLider.setCabecera(cabecera);
		otroLider.setAdministradorId(administrador.getId());
		otroLider.setNombres("Segundo");
		otroLider.setApellidos("Lider");
		otroLider.setDocumento("AI-DOC-2");
		otroLider.setEstado(EstadoLider.ACTIVO);
		guardarVotante(liderRepository.save(otroLider), "103", "Centro", "Escuela 2");

		mockMvc.perform(get("/api/ai/charts/municipio/Centro"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.datasets[0].data[0]").value(2))
				.andExpect(jsonPath("$.data.datasets[0].data[1]").value(1))
				.andExpect(jsonPath("$.data.datasets[0].data[2]").value(2));
	}

	@Test
	@WithMockUser(username = "ai-admin", roles = "ADMIN")
	void graficoComparativoDevuelveConjuntosChartJsVerificados() throws Exception {
		Lider lider = liderRepository.findByUsuario_Id(
				usuarioRepository.findByUsername("ai-leader").orElseThrow().getId()).orElseThrow();
		guardarVotante(lider, "104", "Riomar", "Escuela 3");

		mockMvc.perform(post("/api/ai/charts/comparar")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"municipios\":[\"Centro\",\"Riomar\"]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.labels[0]").value("Centro"))
				.andExpect(jsonPath("$.data.labels[1]").value("Riomar"))
				.andExpect(jsonPath("$.data.datasets[0].data[0]").value(2))
				.andExpect(jsonPath("$.data.datasets[0].data[1]").value(1));
	}

	@Test
	@WithMockUser(username = "ai-admin", roles = "ADMIN")
	void informePdfSeGeneraYSeDescargaComoArchivoPrivado() throws Exception {
		String response = mockMvc.perform(post("/api/ai/reports")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"municipio\":\"Centro\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.id").isNumber())
				.andReturn().getResponse().getContentAsString();
		Long reportId = com.fasterxml.jackson.databind.json.JsonMapper.builder().build()
				.readTree(response).path("data").path("id").asLong();

		mockMvc.perform(get("/api/ai/reports/{id}", reportId))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(result -> assertTrue(result.getResponse().getContentAsByteArray().length > 0));
	}

	@Test
	@WithMockUser(username = "ai-admin", roles = "ADMIN")
	void elHistorialNoSePuedeConsultarDesdeOtraCuenta() throws Exception {
		guardarUsuario("ai-other", Rol.ADMIN);
		ChatConversation conversation = conversationRepository.save(
				new ChatConversation(administrador.getId(), "Privada"));

		mockMvc.perform(get("/api/ai/conversations/{id}", conversation.getId())
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
								.user("ai-other").roles("ADMIN")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "ai-admin", roles = "ADMIN")
	void chatSinApiKeyFallaConEstadoControladoSinLlamarAlProveedor() throws Exception {
		mockMvc.perform(post("/api/ai/chat")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"question\":\"¿Cuántos votantes hay?\"}"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value(containsString("GEMINI_API_KEY")));
	}

	@Test
	void rutasAiRequierenAutenticacion() throws Exception {
		mockMvc.perform(get("/api/ai/conversations"))
				.andExpect(status().isUnauthorized());
	}

	private Usuario guardarUsuario(String username, Rol rol) {
		Usuario usuario = new Usuario();
		usuario.setNombres("Usuario");
		usuario.setApellidos("AI");
		usuario.setUsername(username);
		usuario.setPasswordHash("not-used-in-this-test");
		usuario.setRol(rol);
		usuario.setEstado(EstadoUsuario.ACTIVO);
		return usuarioRepository.save(usuario);
	}

	private void guardarVotante(Lider lider, String document, String municipality, String pollingPlace) {
		Votante votante = new Votante();
		votante.setTipoDocumento(TipoDocumento.CC);
		votante.setNumeroDocumento("AI-" + document);
		votante.setNombres("Persona");
		votante.setApellidos("Prueba");
		votante.setMunicipioVotacion(municipality);
		votante.setPuestoVotacion(pollingPlace);
		votante.setMesaVotacion(document);
		votante.setLider(lider);
		votante.setAdministradorId(administrador.getId());
		votanteRepository.save(votante);
	}
}
