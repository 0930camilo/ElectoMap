package com.campania;

import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.EstadoVotante;
import com.campania.entity.TipoDocumento;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.AuditoriaRepository;
import com.campania.repository.HistorialAsignacionRepository;
import com.campania.repository.VotanteRepository;
import com.campania.service.SmsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LiderIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CabeceraRepository cabeceraRepository;

	@Autowired
	private LiderRepository liderRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private AuditoriaRepository auditoriaRepository;

	@Autowired
	private HistorialAsignacionRepository historialRepository;

	@Autowired
	private VotanteRepository votanteRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@MockitoBean
	private SmsService smsService;

	private Long cabeceraId;

	@BeforeEach
	void prepararCabecera() {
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
		admin = usuarioRepository.save(admin);

		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Centro");
		cabecera.setZona("Urbana");
		cabecera.setLatitud(new BigDecimal("9.242432"));
		cabecera.setLongitud(new BigDecimal("-76.137344"));
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(admin);
		cabeceraId = cabeceraRepository.save(cabecera).getId();
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminPuedeCrearLiderConUsuarioProtegido() throws Exception {
		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Ana",
								  "apellidos":"Pérez",
								  "documento":"123456789",
								  "telefono":"3001234567",
								  "email":"ana@example.com",
								  "username":"ana.lider",
								  "password":"ClaveSegura123!",
								  "cabeceraId":%d
								}
								""".formatted(cabeceraId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.username").value("ana.lider"))
				.andExpect(jsonPath("$.data.cabeceraNombre").value("Centro"))
				.andExpect(jsonPath("$.data.password").doesNotExist());

		Long administradorId = usuarioRepository.findByUsername("test-admin").orElseThrow().getId();
		verify(smsService).enviarMensaje(
				org.mockito.ArgumentMatchers.eq(administradorId),
				org.mockito.ArgumentMatchers.eq("3001234567"),
				org.mockito.ArgumentMatchers.contains("Usuario: ana.lider"));
		verify(smsService).enviarMensaje(
				org.mockito.ArgumentMatchers.eq(administradorId),
				org.mockito.ArgumentMatchers.eq("3001234567"),
				org.mockito.ArgumentMatchers.contains("Clave: ClaveSegura123!"));
		verify(smsService).enviarMensaje(
				org.mockito.ArgumentMatchers.eq(administradorId),
				org.mockito.ArgumentMatchers.eq("3001234567"),
				org.mockito.ArgumentMatchers.contains("Equipo de Admin Prueba"));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminPuedeRestablecerClaveDelLiderSinExponerlaEnLaRespuesta() throws Exception {
		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Ana",
								  "apellidos":"Pérez",
								  "documento":"DOC-CLAVE",
								  "username":"lider-clave",
								  "password":"ClaveInicial123!",
								  "cabeceraId":%d
								}
								""".formatted(cabeceraId)))
				.andExpect(status().isCreated());

		Usuario usuarioLider = usuarioRepository.findByUsername("lider-clave").orElseThrow();
		Lider lider = liderRepository.findByUsuario_Id(usuarioLider.getId()).orElseThrow();
		Long liderId = lider.getId();
		String claveAnterior = usuarioLider.getPasswordHash();

		mockMvc.perform(put("/api/lideres/{id}", liderId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Ana",
								  "apellidos":"Pérez",
								  "documento":"DOC-CLAVE",
								  "nuevaClave":"ClaveRestablecida123!",
								  "cabeceraId":%d
								}
								""".formatted(cabeceraId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.nuevaClave").doesNotExist())
				.andExpect(jsonPath("$.data.password").doesNotExist());

		Usuario actualizado = usuarioRepository.findByUsername("lider-clave").orElseThrow();
		org.junit.jupiter.api.Assertions.assertNotEquals(claveAnterior, actualizado.getPasswordHash());
		org.junit.jupiter.api.Assertions.assertTrue(
				passwordEncoder.matches("ClaveRestablecida123!", actualizado.getPasswordHash()));
	}

	@Test
	@WithMockUser(username = "test-leader-profile", roles = "LIDER")
	void liderPuedeEditarSuPerfilSinModificarSuDocumentoNiOrganizacion() throws Exception {
		Usuario usuarioLider = new Usuario();
		usuarioLider.setNombres("Líder");
		usuarioLider.setApellidos("Inicial");
		usuarioLider.setUsername("test-leader-profile");
		usuarioLider.setPasswordHash("not-used-in-this-test");
		usuarioLider.setRol(Rol.LIDER);
		usuarioLider.setEstado(EstadoUsuario.ACTIVO);
		usuarioLider = usuarioRepository.save(usuarioLider);

		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabeceraRepository.findById(cabeceraId).orElseThrow());
		lider.setAdministradorId(usuarioRepository.findByUsername("test-admin").orElseThrow().getId());
		lider.setNombres("Líder");
		lider.setApellidos("Inicial");
		lider.setDocumento("DOC-PERFIL");
		lider.setEstado(EstadoLider.ACTIVO);
		liderRepository.save(lider);

		for (int i = 0; i < 4; i++) {
			Votante votante = new Votante();
			votante.setTipoDocumento(TipoDocumento.CC);
			votante.setNumeroDocumento("DOC-MAPA-" + i);
			votante.setNombres("Votante");
			votante.setApellidos("Prueba");
			votante.setMesaVotacion("1");
			votante.setEstado(EstadoVotante.CONFIRMADO);
			votante.setLider(lider);
			votante.setAdministradorId(usuarioRepository.findByUsername("test-admin").orElseThrow().getId());
			votanteRepository.save(votante);
		}

		mockMvc.perform(get("/api/lideres/me/cabecera"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.id").value(cabeceraId))
				.andExpect(jsonPath("$.data.nombre").value("Centro"))
				.andExpect(jsonPath("$.data.zona").value("Urbana"))
				.andExpect(jsonPath("$.data.latitud").value(9.242432))
				.andExpect(jsonPath("$.data.longitud").value(-76.137344))
				.andExpect(jsonPath("$.data.estado").value("ACTIVA"))
				.andExpect(jsonPath("$.data.lideresAsignados").value(1))
				.andExpect(jsonPath("$.data.lideres[0]").value("Líder Inicial"))
				.andExpect(jsonPath("$.data.cantidadVotantes").value(4))
				.andExpect(jsonPath("$.data.administradorUsername").doesNotExist());

		mockMvc.perform(put("/api/perfil/me")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Nombre Nuevo",
								  "apellidos":"Apellido Nuevo",
								  "username":"test-leader-profile",
								  "email":"lider@example.com",
								  "telefono":"3001234567"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.nombres").value("Nombre Nuevo"))
				.andExpect(jsonPath("$.data.telefono").value("3001234567"))
				.andExpect(jsonPath("$.data.rol").value("LIDER"));

		Lider actualizado = liderRepository.findByUsuario_Id(usuarioLider.getId()).orElseThrow();
		org.junit.jupiter.api.Assertions.assertEquals("DOC-PERFIL", actualizado.getDocumento());
		org.junit.jupiter.api.Assertions.assertEquals("Apellido Nuevo", actualizado.getApellidos());
		org.junit.jupiter.api.Assertions.assertEquals("lider@example.com", actualizado.getEmail());

		mockMvc.perform(put("/api/perfil/me")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Nombre Conservado",
								  "apellidos":"Apellido Nuevo",
								  "username":"test-leader-profile"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.email").value("lider@example.com"))
				.andExpect(jsonPath("$.data.telefono").value("3001234567"));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorPuedeConsultarSuPerfilAutenticado() throws Exception {
		mockMvc.perform(get("/api/perfil/me"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.nombres").value("Admin"))
				.andExpect(jsonPath("$.data.apellidos").value("Prueba"))
				.andExpect(jsonPath("$.data.username").value("test-admin"))
				.andExpect(jsonPath("$.data.rol").value("ADMIN"))
				.andExpect(jsonPath("$.data.password").doesNotExist());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void cabeceraPropiaPermiteVariosLideres() throws Exception {
		for (int index = 1; index <= 2; index++) {
			mockMvc.perform(post("/api/lideres")
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{
									  "nombres":"Líder",
									  "apellidos":"Número %d",
									  "documento":"DOC00000%d",
									  "username":"lider.numero%d",
									  "password":"ClaveSegura123!",
									  "cabeceraId":%d
									}
									""".formatted(index, index, index, cabeceraId)))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.data.cabeceraId").value(cabeceraId));
		}
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.get("/api/lideres?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(2));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminNoPuedeAsignarLiderACabeceraDeOtroAdministrador() throws Exception {
		Usuario otroAdmin = new Usuario();
		otroAdmin.setNombres("Otro");
		otroAdmin.setApellidos("Administrador");
		otroAdmin.setUsername("otro-admin");
		otroAdmin.setPasswordHash("not-used-in-this-test");
		otroAdmin.setRol(Rol.ADMIN);
		otroAdmin.setEstado(EstadoUsuario.ACTIVO);
		otroAdmin = usuarioRepository.save(otroAdmin);

		Cabecera cabeceraAjena = new Cabecera();
		cabeceraAjena.setNombre("Ajena");
		cabeceraAjena.setEstado(EstadoCabecera.ACTIVA);
		cabeceraAjena.setUsuario(otroAdmin);
		Long cabeceraAjenaId = cabeceraRepository.save(cabeceraAjena).getId();

		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Ana",
								  "apellidos":"Pérez",
								  "documento":"DOC-AJENO",
								  "username":"ana.ajena",
								  "password":"ClaveSegura123!",
								  "cabeceraId":%d
								}
								""".formatted(cabeceraAjenaId)))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void documentoDeLiderSePuedeReutilizarEnOrganizacionesDistintas() throws Exception {
		Usuario otroAdmin = new Usuario();
		otroAdmin.setNombres("Otro");
		otroAdmin.setApellidos("Administrador");
		otroAdmin.setUsername("otro-admin-documento");
		otroAdmin.setPasswordHash("not-used-in-this-test");
		otroAdmin.setRol(Rol.ADMIN);
		otroAdmin.setEstado(EstadoUsuario.ACTIVO);
		otroAdmin = usuarioRepository.save(otroAdmin);
		Cabecera otraCabecera = new Cabecera();
		otraCabecera.setNombre("Otra");
		otraCabecera.setEstado(EstadoCabecera.ACTIVA);
		otraCabecera.setUsuario(otroAdmin);
		Long otraCabeceraId = cabeceraRepository.save(otraCabecera).getId();

		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombres":"Ana","apellidos":"Pérez","documento":"DOC-COMPARTIDO",
								 "username":"lider-primera-org","password":"ClaveSegura123!","cabeceraId":%d}
								""".formatted(cabeceraId)))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/lideres")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
								.user("otro-admin-documento").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombres":"Luis","apellidos":"Gómez","documento":"DOC-COMPARTIDO",
								 "username":"lider-segunda-org","password":"ClaveSegura123!","cabeceraId":%d}
								""".formatted(otraCabeceraId)))
				.andExpect(status().isCreated());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void documentoDeLiderNoSePuedeRepetirEnLaMismaOrganizacion() throws Exception {
		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombres":"Ana","apellidos":"Pérez","documento":"DOC-REPETIDO",
								 "username":"lider-primero","password":"ClaveSegura123!","cabeceraId":%d}
								""".formatted(cabeceraId)))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombres":"Luis","apellidos":"Gómez","documento":"DOC-REPETIDO",
								 "username":"lider-segundo","password":"ClaveSegura123!","cabeceraId":%d}
								""".formatted(cabeceraId)))
				.andExpect(status().isConflict());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void noPermiteCrearLiderEnCabeceraInactiva() throws Exception {
		Cabecera cabecera = cabeceraRepository.findById(cabeceraId).orElseThrow();
		cabecera.setEstado(EstadoCabecera.INACTIVA);
		cabeceraRepository.save(cabecera);

		mockMvc.perform(post("/api/lideres")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Ana",
								  "apellidos":"Pérez",
								  "documento":"123456789",
								  "username":"ana.lider",
								  "password":"ClaveSegura123!",
								  "cabeceraId":%d
								}
								""".formatted(cabeceraId)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}
}
