package com.campania;

import com.campania.repository.CabeceraRepository;
import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoVotante;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.TipoDocumento;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.AuditoriaRepository;
import com.campania.repository.HistorialAsignacionRepository;
import com.campania.repository.LiderRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CabeceraIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CabeceraRepository cabeceraRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private AuditoriaRepository auditoriaRepository;

	@Autowired
	private HistorialAsignacionRepository historialRepository;

	@Autowired
	private VotanteRepository votanteRepository;

	@Autowired
	private LiderRepository liderRepository;

	@BeforeEach
	void limpiarCabeceras() {
		auditoriaRepository.deleteAll();
		historialRepository.deleteAll();
		votanteRepository.deleteAll();
		liderRepository.deleteAll();
		cabeceraRepository.deleteAll();
		usuarioRepository.deleteAll();
		Usuario admin = new Usuario();
		admin.setNombres("Admin");
		admin.setApellidos("Prueba");
		admin.setUsername("test-admin");
		admin.setPasswordHash("not-used-in-this-test");
		admin.setRol(Rol.ADMIN);
		admin.setEstado(EstadoUsuario.ACTIVO);
		usuarioRepository.save(admin);
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminPuedeCrearYConsultarCabecera() throws Exception {
		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Centro","descripcion":"Zona central","zona":"Urbana","latitud":4.711,"longitud":-74.0721}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.nombre").value("Centro"))
				.andExpect(jsonPath("$.data.latitud").value(4.711))
				.andExpect(jsonPath("$.data.longitud").value(-74.0721))
				.andExpect(jsonPath("$.data.administradorUsername").value("test-admin"))
				.andExpect(jsonPath("$.data.estado").value("ACTIVA"));

		mockMvc.perform(get("/api/cabeceras?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1));

		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Norte","descripcion":"Zona norte","zona":"Rural","latitud":5.5353,"longitud":-73.3678}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.administradorUsername").value("test-admin"));
		mockMvc.perform(get("/api/cabeceras?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorPuedeFiltrarCabecerasPorNombreParcialSinDistinguirMayusculas() throws Exception {
		for (String nombre : new String[]{"Centro Norte", "Centro Sur", "Occidente"}) {
			mockMvc.perform(post("/api/cabeceras")
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"nombre":"%s","descripcion":"Zona","zona":"Urbana","latitud":4.711,"longitud":-74.0721}
									""".formatted(nombre)))
					.andExpect(status().isCreated());
		}

		mockMvc.perform(get("/api/cabeceras?page=0&size=10&nombre=centro"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2))
				.andExpect(jsonPath("$.data.content[0].nombre").value("Centro Norte"))
				.andExpect(jsonPath("$.data.content[1].nombre").value("Centro Sur"));

		mockMvc.perform(get("/api/cabeceras?page=0&size=10").param("nombre", "Norte"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].nombre").value("Centro Norte"));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorSoloConsultaSusCabeceras() throws Exception {
		Usuario otroAdmin = new Usuario();
		otroAdmin.setNombres("Otro");
		otroAdmin.setApellidos("Admin");
		otroAdmin.setUsername("otro-admin");
		otroAdmin.setPasswordHash("not-used-in-this-test");
		otroAdmin.setRol(Rol.ADMIN);
		otroAdmin.setEstado(EstadoUsuario.ACTIVO);
		otroAdmin = usuarioRepository.save(otroAdmin);

		com.campania.entity.Cabecera ajena = new com.campania.entity.Cabecera();
		ajena.setNombre("Cabecera ajena");
		ajena.setEstado(com.campania.entity.EstadoCabecera.ACTIVA);
		ajena.setUsuario(otroAdmin);
		Long cabeceraAjenaId = cabeceraRepository.save(ajena).getId();

		mockMvc.perform(get("/api/cabeceras?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(0));
		mockMvc.perform(get("/api/cabeceras/{id}", cabeceraAjenaId))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorConsultaCabecerasDelDatasetParaElMapa() throws Exception {
		mockMvc.perform(get("/api/cabeceras/dataset/mapa"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.length()").value(11))
				.andExpect(jsonPath("$.data[0].nombre").value("principal"))
				.andExpect(jsonPath("$.data[0].latitud").value(9.2419464))
				.andExpect(jsonPath("$.data[0].longitud").value(-76.1301711))
				.andExpect(jsonPath("$.data[0].partidoGanadorHistorico").value("consecervador"))
				.andExpect(jsonPath("$.data[0].color").value("#1D4ED8"));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorConsultaResumenGeneralDeVotosYMargenes() throws Exception {
		mockMvc.perform(get("/api/cabeceras/dataset/mapa/resumen"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalVotosValidos").value(16453))
				.andExpect(jsonPath("$.data.partidoGanadorHistorico").value("consecervador"))
				.andExpect(jsonPath("$.data.colorGanadorHistorico").value("#1D4ED8"))
				.andExpect(jsonPath("$.data.diferenciaVotosPrimerSegundo").value(446))
				.andExpect(jsonPath("$.data.diferenciaPorcentualPrimerSegundo").value(2.71))
				.andExpect(jsonPath("$.data.partidos[0].votos").value(8180))
				.andExpect(jsonPath("$.data.partidos[0].porcentajeVotosValidos").value(49.72))
				.andExpect(jsonPath("$.data.partidos[1].diferenciaVotosContraGanador").value(446))
				.andExpect(jsonPath("$.data.partidos[2].diferenciaVotosContraGanador").value(7641));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorComparaDatasetConCoberturaAgregadaDeSusCabeceras() throws Exception {
		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"PRINCIPAL","descripcion":"Cabecera de prueba","zona":"Centro","latitud":9.24,"longitud":-76.13}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/cabeceras/dataset/mapa/analisis-organizacion"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalVotantesRegistrados").value(0))
				.andExpect(jsonPath("$.data.totalCabecerasAdministrador").value(1))
				.andExpect(jsonPath("$.data.cabecerasConCoordenadas").value(1))
				.andExpect(jsonPath("$.data.cabecerasConCoincidenciaHistorica").value(1))
				.andExpect(jsonPath("$.data.resumenHistoricoGeneral.partidoGanadorHistorico")
						.value("consecervador"))
				.andExpect(jsonPath("$.data.cabeceras[0].coincidenciaHistoricaPorNombre").value(true))
				.andExpect(jsonPath("$.data.cabeceras[0].resultadoHistorico.votosPorPartido.liberal")
						.value(3077));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void analisisCuentaRegistrosVigentesDeLaOrganizacionSinExponerDatosPersonales() throws Exception {
		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Principal","descripcion":"Cabecera de prueba","zona":"Centro","latitud":9.24,"longitud":-76.13}
								"""))
				.andExpect(status().isCreated());

		Usuario administrador = usuarioRepository.findByUsername("test-admin").orElseThrow();
		Cabecera cabecera = cabeceraRepository.findAllByUsuario_Username("test-admin").get(0);
		Usuario usuarioLider = new Usuario();
		usuarioLider.setNombres("Lider");
		usuarioLider.setApellidos("Prueba");
		usuarioLider.setUsername("test-leader");
		usuarioLider.setPasswordHash("not-used-in-this-test");
		usuarioLider.setRol(Rol.LIDER);
		usuarioLider.setEstado(EstadoUsuario.ACTIVO);
		usuarioLider = usuarioRepository.save(usuarioLider);

		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres("Lider");
		lider.setApellidos("Prueba");
		lider.setDocumento("LIDER-001");
		lider.setEstado(EstadoLider.ACTIVO);
		lider = liderRepository.save(lider);

		Votante votante = new Votante();
		votante.setTipoDocumento(TipoDocumento.CC);
		votante.setNumeroDocumento("VOTANTE-001");
		votante.setNombres("Persona");
		votante.setApellidos("Prueba");
		votante.setEstado(EstadoVotante.PENDIENTE);
		votante.setLider(lider);
		votante.setAdministradorId(administrador.getId());
		votanteRepository.save(votante);

		mockMvc.perform(get("/api/cabeceras/dataset/mapa/analisis-organizacion"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalVotantesRegistrados").value(1))
				.andExpect(jsonPath("$.data.cabeceras[0].votantesRegistrados").value(1))
				.andExpect(jsonPath("$.data.cabeceras[0].porcentajeRegistrosOrganizacion").value(100.0))
				.andExpect(jsonPath("$.data.cabeceras[0].resultadoHistorico.nombre").value("principal"))
				.andExpect(jsonPath("$.data.cabeceras[0].numeroDocumento").doesNotExist());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void comparaPartidoElegidoContraRegistrosVigentesEnCabecerasCoincidentes() throws Exception {
		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Principal","descripcion":"Cabecera de prueba","zona":"Centro","latitud":9.24,"longitud":-76.13}
								"""))
				.andExpect(status().isCreated());

		Usuario administrador = usuarioRepository.findByUsername("test-admin").orElseThrow();
		Cabecera cabecera = cabeceraRepository.findAllByUsuario_Username("test-admin").get(0);
		Usuario usuarioLider = new Usuario();
		usuarioLider.setNombres("Lider");
		usuarioLider.setApellidos("Prueba");
		usuarioLider.setUsername("test-leader");
		usuarioLider.setPasswordHash("not-used-in-this-test");
		usuarioLider.setRol(Rol.LIDER);
		usuarioLider.setEstado(EstadoUsuario.ACTIVO);
		usuarioLider = usuarioRepository.save(usuarioLider);

		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres("Lider");
		lider.setApellidos("Prueba");
		lider.setDocumento("LIDER-002");
		lider.setEstado(EstadoLider.ACTIVO);
		lider = liderRepository.save(lider);

		for (String[] registro : new String[][]{
				{"VOTANTE-002", "PENDIENTE"},
				{"VOTANTE-003", "NO_INTERESADO"}
		}) {
			Votante votante = new Votante();
			votante.setTipoDocumento(TipoDocumento.CC);
			votante.setNumeroDocumento(registro[0]);
			votante.setNombres("Persona");
			votante.setApellidos("Prueba");
			votante.setEstado(EstadoVotante.valueOf(registro[1]));
			votante.setLider(lider);
			votante.setAdministradorId(administrador.getId());
			votanteRepository.save(votante);
		}

		mockMvc.perform(get("/api/cabeceras/dataset/mapa/avance-partido")
						.param("partido", "LIBERAL"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.partidoSeleccionado").value("liberal"))
				.andExpect(jsonPath("$.data.votosHistoricosPartido").value(3077))
				.andExpect(jsonPath("$.data.porcentajeHistoricoPartido").value(45.97))
				.andExpect(jsonPath("$.data.totalRegistrosOrganizacion").value(2))
				.andExpect(jsonPath("$.data.posiblesVotantesRegistradosComparables").value(1))
				.andExpect(jsonPath("$.data.registrosNoInteresadosComparables").value(1))
				.andExpect(jsonPath("$.data.diferenciaContraReferenciaHistorica").value(3076))
				.andExpect(jsonPath("$.data.avancePorcentualReferencia").value(0.03))
				.andExpect(jsonPath("$.data.avancePorCabecera[0].registrosPorEstado.PENDIENTE").value(1))
				.andExpect(jsonPath("$.data.avancePorCabecera[0].registrosPorEstado.NO_INTERESADO").value(1))
				.andExpect(jsonPath("$.data.aclaracion").exists());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "LIDER")
	void liderNoPuedeAdministrarCabeceras() throws Exception {
		mockMvc.perform(get("/api/cabeceras"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void crearCabeceraValidaElNombre() throws Exception {
		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":" ","descripcion":"","zona":""}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void crearCabeceraRechazaCoordenadasFueraDeRango() throws Exception {
		mockMvc.perform(post("/api/cabeceras")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombre":"Centro","latitud":91,"longitud":-74}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}
}
