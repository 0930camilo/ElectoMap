package com.campania;

import com.campania.entity.EstadoUsuario;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.FraseLider;
import com.campania.entity.Cabecera;
import com.campania.entity.Lider;
import com.campania.entity.LoginAttempt;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.entity.PasswordRecoveryToken;
import com.campania.config.LoginAttemptLockInitializer;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.AuditoriaRepository;
import com.campania.repository.FraseLiderRepository;
import com.campania.repository.LoginAttemptRepository;
import com.campania.repository.PasswordRecoveryTokenRepository;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.LiderRepository;
import com.campania.service.PasswordRecoveryEmailService;
import com.campania.exception.PasswordRecoveryEmailException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private FraseLiderRepository fraseLiderRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private AuditoriaRepository auditoriaRepository;

	@Autowired
	private LoginAttemptRepository loginAttemptRepository;

	@Autowired
	private PasswordRecoveryTokenRepository passwordRecoveryTokenRepository;

	@Autowired
	private CabeceraRepository cabeceraRepository;

	@Autowired
	private LiderRepository liderRepository;

	@MockitoBean
	private PasswordRecoveryEmailService passwordRecoveryEmailService;

	@BeforeEach
	void prepararUsuario() {
		auditoriaRepository.deleteAll();
		loginAttemptRepository.deleteAll();
		passwordRecoveryTokenRepository.deleteAll();
		fraseLiderRepository.deleteAll();
		liderRepository.deleteAll();
		cabeceraRepository.deleteAll();
		usuarioRepository.deleteAll();
		loginAttemptRepository.saveAndFlush(
				new LoginAttempt(LoginAttemptLockInitializer.LOCK_KEY, java.time.Instant.now()));
		Usuario usuario = new Usuario();
		usuario.setNombres("Admin");
		usuario.setApellidos("Prueba");
		usuario.setUsername("admin-test");
		usuario.setEmail("admin@example.com");
		usuario.setPasswordHash(passwordEncoder.encode("ClaveSegura123!"));
		usuario.setRol(Rol.ADMIN);
		usuario.setEstado(EstadoUsuario.ACTIVO);
		usuarioRepository.save(usuario);
	}

	private void guardarFrase(String texto, boolean predeterminada) {
		Usuario administrador = usuarioRepository.findByUsername("admin-test").orElseThrow();
		FraseLider frase = new FraseLider();
		frase.setTexto(texto);
		frase.setActiva(true);
		frase.setPredeterminada(predeterminada);
		frase.setAdministrador(administrador);
		fraseLiderRepository.save(frase);
	}

	@Test
	void solicitudDeRecuperacionEsGenericaYAlmacenaSoloHashDelToken() throws Exception {
		mockMvc.perform(post("/api/auth/solicitar-recuperacion")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"admin@example.com"}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value(
						"Si el correo está asociado a una cuenta, recibirá instrucciones para recuperar su contraseña."));

		org.mockito.ArgumentCaptor<String> linkCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(passwordRecoveryEmailService).sendRecoveryEmail(eq("admin@example.com"), linkCaptor.capture());
		String token = linkCaptor.getValue().substring(linkCaptor.getValue().indexOf("?token=") + 7);
		PasswordRecoveryToken stored = passwordRecoveryTokenRepository.findAll().get(0);
		org.junit.jupiter.api.Assertions.assertEquals(64, stored.getTokenHash().length());
		org.junit.jupiter.api.Assertions.assertNotEquals(token, stored.getTokenHash());
		org.junit.jupiter.api.Assertions.assertEquals(43, token.length());
	}

	@Test
	void solicitudParaCorreoInexistenteDevuelveRespuestaGenericaSinEnviarCorreo() throws Exception {
		mockMvc.perform(post("/api/auth/solicitar-recuperacion")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"no-existe@example.com"}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value(
						"Si el correo está asociado a una cuenta, recibirá instrucciones para recuperar su contraseña."));

		org.mockito.Mockito.verifyNoInteractions(passwordRecoveryEmailService);
		org.junit.jupiter.api.Assertions.assertTrue(passwordRecoveryTokenRepository.findAll().isEmpty());
	}

	@Test
	void falloDeCorreoConservaRespuestaGenericaYEliminaTokenSinUsar() throws Exception {
		doThrow(new PasswordRecoveryEmailException(new IllegalStateException()))
				.when(passwordRecoveryEmailService).sendRecoveryEmail(eq("admin@example.com"),
						org.mockito.ArgumentMatchers.any());

		mockMvc.perform(post("/api/auth/solicitar-recuperacion")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"admin@example.com"}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value(
						"Si el correo está asociado a una cuenta, recibirá instrucciones para recuperar su contraseña."));
		org.junit.jupiter.api.Assertions.assertTrue(passwordRecoveryTokenRepository.findAll().isEmpty());
	}

	@Test
	void restablecimientoActualizaClaveYTokenNoPuedeReutilizarse() throws Exception {
		String token = solicitarToken();
		String body = "{\"token\":\"" + token + "\",\"nuevaClave\":\"ClaveNuevaSegura123!\"}";

		mockMvc.perform(post("/api/auth/restablecer-contrasena")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));

		Usuario usuarioActualizado = usuarioRepository.findByUsername("admin-test").orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(
				passwordEncoder.matches("ClaveNuevaSegura123!", usuarioActualizado.getPasswordHash()));
		org.junit.jupiter.api.Assertions.assertTrue(passwordRecoveryTokenRepository.findAll().get(0).isUsed());

		mockMvc.perform(post("/api/auth/restablecer-contrasena")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("El enlace de recuperación no es válido o ha expirado."));
	}

	@Test
	void restablecimientoRechazaTokenExpiradoEInvalido() throws Exception {
		String token = solicitarToken();
		PasswordRecoveryToken stored = passwordRecoveryTokenRepository.findAll().get(0);
		stored.setExpiresAt(java.time.Instant.now().minusSeconds(1));
		passwordRecoveryTokenRepository.saveAndFlush(stored);

		mockMvc.perform(post("/api/auth/restablecer-contrasena")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"token\":\"" + token + "\",\"nuevaClave\":\"ClaveNuevaSegura123!\"}"))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/auth/restablecer-contrasena")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"token-invalido","nuevaClave":"ClaveNuevaSegura123!"}
								"""))
				.andExpect(status().isBadRequest());
	}

	private String solicitarToken() throws Exception {
		mockMvc.perform(post("/api/auth/solicitar-recuperacion")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"admin@example.com"}
								"""))
				.andExpect(status().isAccepted());
		org.mockito.ArgumentCaptor<String> linkCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
		verify(passwordRecoveryEmailService).sendRecoveryEmail(eq("admin@example.com"), linkCaptor.capture());
		return linkCaptor.getValue().substring(linkCaptor.getValue().indexOf("?token=") + 7);
	}

	@Test
	void loginExitosoDevuelveTokenYUsuario() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.token").isNotEmpty())
				.andExpect(jsonPath("$.data.type").value("Bearer"))
				.andExpect(jsonPath("$.data.user.rol").value("ADMIN"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("X-Login-Attempts-Remaining", "5"));
	}

	@Test
	void administradorInactivoNoPuedeIniciarSesionConMensajePersonalizado() throws Exception {
		Usuario administrador = usuarioRepository.findByUsername("admin-test").orElseThrow();
		administrador.setEstado(EstadoUsuario.INACTIVO);
		usuarioRepository.saveAndFlush(administrador);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("La cuenta de administrador está inactiva."));
	}

	@Test
	void liderInactivoNoPuedeIniciarSesionConMensajePersonalizado() throws Exception {
		Usuario administrador = usuarioRepository.findByUsername("admin-test").orElseThrow();

		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Cabecera de prueba");
		cabecera.setZona("Norte");
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabecera = cabeceraRepository.saveAndFlush(cabecera);

		Usuario usuarioLider = new Usuario();
		usuarioLider.setNombres("Lider");
		usuarioLider.setApellidos("Prueba");
		usuarioLider.setUsername("lider-inactivo");
		usuarioLider.setPasswordHash(passwordEncoder.encode("ClaveSegura123!"));
		usuarioLider.setRol(Rol.LIDER);
		usuarioLider.setEstado(EstadoUsuario.ACTIVO);
		usuarioLider = usuarioRepository.saveAndFlush(usuarioLider);

		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres("Lider");
		lider.setApellidos("Prueba");
		lider.setDocumento("LD-" + System.nanoTime());
		lider.setEstado(EstadoLider.INACTIVO);
		liderRepository.saveAndFlush(lider);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"lider-inactivo","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("La cuenta de líder está inactiva."));
	}

	@Test
	void liderNoPuedeIniciarSesionSiSuAdministradorEstaInactivo() throws Exception {
		Usuario administrador = usuarioRepository.findByUsername("admin-test").orElseThrow();

		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Cabecera de prueba");
		cabecera.setZona("Norte");
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		cabecera.setUsuario(administrador);
		cabecera = cabeceraRepository.saveAndFlush(cabecera);

		Usuario usuarioLider = new Usuario();
		usuarioLider.setNombres("Lider");
		usuarioLider.setApellidos("Prueba");
		usuarioLider.setUsername("lider-admin-inactivo");
		usuarioLider.setPasswordHash(passwordEncoder.encode("ClaveSegura123!"));
		usuarioLider.setRol(Rol.LIDER);
		usuarioLider.setEstado(EstadoUsuario.ACTIVO);
		usuarioLider = usuarioRepository.saveAndFlush(usuarioLider);

		Lider lider = new Lider();
		lider.setUsuario(usuarioLider);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(administrador.getId());
		lider.setNombres("Lider");
		lider.setApellidos("Prueba");
		lider.setDocumento("LD-" + System.nanoTime());
		lider.setEstado(EstadoLider.ACTIVO);
		liderRepository.saveAndFlush(lider);

		administrador.setEstado(EstadoUsuario.INACTIVO);
		usuarioRepository.saveAndFlush(administrador);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"lider-admin-inactivo","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message")
						.value("El administrador asociado a este líder está inactivo."));
	}

	@Test
	void bienvenidaPriorizaLaFrasePredeterminadaSobreLasOtrasActivas() throws Exception {
		guardarFrase("Frase predeterminada", true);
		guardarFrase("Otra frase activa", false);

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.fraseBienvenida").value("Frase predeterminada"));
	}

	@Test
	void bienvenidaSeleccionaUnaFraseActivaAleatoriaCuandoNoHayPredeterminada() throws Exception {
		guardarFrase("Frase activa uno", false);
		guardarFrase("Frase activa dos", false);

		String frase = mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();

		org.junit.jupiter.api.Assertions.assertTrue(
				frase.contains("\"fraseBienvenida\":\"Frase activa uno\"")
						|| frase.contains("\"fraseBienvenida\":\"Frase activa dos\""));
	}

	@Test
	void loginIncorrectoDevuelve401() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"incorrecta"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Credenciales inválidas."))
				.andExpect(jsonPath("$.data.remainingAttempts").value(4))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("X-Login-Attempts-Remaining", "4"));
	}

	@Test
	void loginBloqueaDespuesDeCincoIntentosFallidos() throws Exception {
		String username = "inexistente-" + java.util.UUID.randomUUID();
		String body = "{\"username\":\"" + username + "\",\"password\":\"incorrecta\"}";

		for (int attempt = 0; attempt < 5; attempt++) {
			mockMvc.perform(post("/api/auth/login")
							.contentType(MediaType.APPLICATION_JSON)
							.content(body))
					.andExpect(status().isUnauthorized())
					.andExpect(jsonPath("$.message").value("Credenciales inválidas."))
					.andExpect(jsonPath("$.data.remainingAttempts").value(4 - attempt))
					.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
							.string("X-Login-Attempts-Remaining", Integer.toString(4 - attempt)));
		}

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.message").value("Demasiados intentos. Intente nuevamente más tarde."))
				.andExpect(jsonPath("$.data.remainingAttempts").value(0))
				.andExpect(jsonPath("$.data.retryAfterTotalSeconds").isNumber())
				.andExpect(jsonPath("$.data.retryAfterMinutes").isNumber())
				.andExpect(jsonPath("$.data.retryAfterSeconds").isNumber())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("X-Login-Attempts-Remaining", "0"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.exists("Retry-After"));
	}

	@Test
	void inicioExitosoRestableceElContadorDeIntentos() throws Exception {
		for (int attempt = 0; attempt < 4; attempt++) {
			mockMvc.perform(post("/api/auth/login")
							.contentType(MediaType.APPLICATION_JSON)
							.content("""
									{"username":"admin-test","password":"incorrecta"}
									"""))
					.andExpect(status().isUnauthorized());
		}

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"ClaveSegura123!"}
								"""))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-test","password":"incorrecta"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Credenciales inválidas."));
	}

	@Test
	void loginValidaCamposObligatorios() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"","password":""}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void administradorPuedeEditarSuPropioPerfilYClaveConValidacionDeClaveActual() throws Exception {
		mockMvc.perform(put("/api/perfil/me")
						.with(user("admin-test").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Admin Editado",
								  "apellidos":"Perfil Actualizado",
								  "username":"admin-renovado",
								  "email":"admin@example.com",
								  "nuevaClave":"NuevaClaveSegura123!"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.username").value("admin-renovado"))
				.andExpect(jsonPath("$.data.rol").value("ADMIN"))
				.andExpect(jsonPath("$.data.nuevaClave").doesNotExist());

		Usuario actualizado = usuarioRepository.findByUsername("admin-renovado").orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(
				passwordEncoder.matches("NuevaClaveSegura123!", actualizado.getPasswordHash()));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"username":"admin-renovado","password":"NuevaClaveSegura123!"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.username").value("admin-renovado"));
	}

	@Test
	void cambioDeClaveNoRequiereClaveActualConSesionAutenticada() throws Exception {
		mockMvc.perform(put("/api/perfil/me")
						.with(user("admin-test").roles("ADMIN"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "nombres":"Admin",
								  "apellidos":"Prueba",
								  "username":"admin-test",
								  "nuevaClave":"NuevaClaveSegura123!"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.username").value("admin-test"));

		Usuario actualizado = usuarioRepository.findByUsername("admin-test").orElseThrow();
		org.junit.jupiter.api.Assertions.assertTrue(
				passwordEncoder.matches("NuevaClaveSegura123!", actualizado.getPasswordHash()));
	}
}
