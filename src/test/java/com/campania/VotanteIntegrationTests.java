package com.campania;

import com.campania.entity.Cabecera;
import com.campania.entity.EstadoCabecera;
import com.campania.entity.EstadoLider;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.TipoDocumento;
import com.campania.entity.Usuario;
import com.campania.repository.AuditoriaRepository;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.HistorialAsignacionRepository;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import com.campania.service.SmsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.ByteArrayInputStream;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.anyString;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VotanteIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private CabeceraRepository cabeceraRepository;

	@Autowired
	private LiderRepository liderRepository;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private VotanteRepository votanteRepository;

	@Autowired
	private HistorialAsignacionRepository historialRepository;

	@Autowired
	private AuditoriaRepository auditoriaRepository;

	@MockitoBean
	private SmsService smsService;

	private Long primerLiderId;
	private Long segundoLiderId;

	@BeforeEach
	void prepararDatos() {
		historialRepository.deleteAll();
		auditoriaRepository.deleteAll();
		votanteRepository.deleteAll();
		liderRepository.deleteAll();
		cabeceraRepository.deleteAll();
		usuarioRepository.deleteAll();

		Cabecera cabecera = new Cabecera();
		cabecera.setNombre("Centro");
		cabecera.setEstado(EstadoCabecera.ACTIVA);
		Usuario admin = nuevoUsuario("test-admin", Rol.ADMIN);
		admin = usuarioRepository.save(admin);
		cabecera.setUsuario(admin);
		cabecera = cabeceraRepository.save(cabecera);
		Usuario usuarioLiderUno = usuarioRepository.save(nuevoUsuario("test-leader", Rol.LIDER));
		Usuario usuarioLiderDos = usuarioRepository.save(nuevoUsuario("other-leader", Rol.LIDER));
		primerLiderId = liderRepository.save(nuevoLider(usuarioLiderUno, cabecera, "100000001")).getId();
		segundoLiderId = liderRepository.save(nuevoLider(usuarioLiderDos, cabecera, "100000002")).getId();
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void registraVotanteAsociadoAutomaticamenteAlLiderAutenticado() throws Exception {
		mockMvc.perform(post("/api/votantes")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tipoDocumento":"CC",
								  "numeroDocumento":"1234567890",
								  "nombres":"Juan",
								  "apellidos":"Pérez",
								  "telefono":"3137876062",
								  "departamentoVotacion":"Córdoba",
								  "municipioVotacion":"Moñitos",
								  "puestoVotacion":"I.E. OBDULIO MAYO SCARPETA",
								  "direccion":"CALLE 22B N° 9-17",
								  "mesaVotacion":"12",
								  "estado":"INTERESADO"
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.numeroDocumento").value("1234567890"))
				.andExpect(jsonPath("$.data.departamentoVotacion").value("Córdoba"))
				.andExpect(jsonPath("$.data.municipioVotacion").value("Moñitos"))
				.andExpect(jsonPath("$.data.puestoVotacion").value("I.E. OBDULIO MAYO SCARPETA"))
				.andExpect(jsonPath("$.data.direccion").value("CALLE 22B N° 9-17"))
				.andExpect(jsonPath("$.data.email").doesNotExist())
				.andExpect(jsonPath("$.data.mesaVotacion").value("12"))
				.andExpect(jsonPath("$.data.telefono").value("+573137876062"))
				.andExpect(jsonPath("$.data.aceptaSms").value(true))
				.andExpect(jsonPath("$.data.liderId").value(primerLiderId));
		verify(smsService).enviarAgradecimiento("+573137876062", "Usuario Prueba");
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void enviaSmsDeAgradecimientoCuandoElConsentimientoEsExplicito() throws Exception {
		mockMvc.perform(post("/api/votantes")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tipoDocumento":"CC",
								  "numeroDocumento":"1234567891",
								  "nombres":"Ana",
								  "apellidos":"Pérez",
								  "telefono":"3137876062",
								  "mesaVotacion":"12",
								  "aceptaSms":true
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.aceptaSms").value(true));

		verify(smsService).enviarAgradecimiento("+573137876062", "Usuario Prueba");
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void permiteDesactivarElSmsDeAgradecimientoExpresamente() throws Exception {
		mockMvc.perform(post("/api/votantes")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tipoDocumento":"CC",
								  "numeroDocumento":"1234567893",
								  "nombres":"Luis",
								  "apellidos":"Pérez",
								  "telefono":"3137876062",
								  "mesaVotacion":"12",
								  "aceptaSms":false
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.telefono").value("+573137876062"))
				.andExpect(jsonPath("$.data.aceptaSms").value(false));

		verifyNoInteractions(smsService);
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorPuedeEnviarSmsDePruebaSinRegistrarVotante() throws Exception {
		mockMvc.perform(post("/api/sms/prueba")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"telefono\":\"+573001234567\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("SMS de prueba enviado correctamente."));

		verify(smsService).enviarSmsPrueba("+573001234567");
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderNoPuedeUsarElEndpointDePruebaSms() throws Exception {
		mockMvc.perform(post("/api/sms/prueba")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"telefono\":\"+573001234567\"}"))
				.andExpect(status().isForbidden());

		verifyNoInteractions(smsService);
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void validaFormatoE164EnEndpointDePruebaSms() throws Exception {
		mockMvc.perform(post("/api/sms/prueba")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"telefono\":\"3001234567\"}"))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(smsService);
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorPuedeEnviarSmsConConsentimientoConfirmado() throws Exception {
		mockMvc.perform(post("/api/sms/enviar")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "telefono":"+573001234567",
								  "consentimientoConfirmado":true
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));

		verify(smsService).enviarMensajePrueba("+573001234567");
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void smsPersonalRequiereConsentimientoYMensajeValido() throws Exception {
		mockMvc.perform(post("/api/sms/enviar")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "telefono":"+573001234567",
								  "consentimientoConfirmado":false
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/sms/enviar")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "telefono":"3001234567",
								  "consentimientoConfirmado":true
								}
								"""))
				.andExpect(status().isBadRequest());

		verifyNoInteractions(smsService);
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderNoPuedeEnviarSmsPersonal() throws Exception {
		mockMvc.perform(post("/api/sms/enviar")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "telefono":"+573001234567",
								  "consentimientoConfirmado":true
								}
								"""))
				.andExpect(status().isForbidden());

		verifyNoInteractions(smsService);
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void falloDelProveedorSmsNoDeshaceElRegistro() throws Exception {
		doThrow(new IllegalStateException("Proveedor no disponible"))
				.when(smsService).enviarAgradecimiento(anyString(), anyString());

		mockMvc.perform(post("/api/votantes")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tipoDocumento":"CC",
								  "numeroDocumento":"1234567892",
								  "nombres":"Luis",
								  "apellidos":"Pérez",
								  "telefono":"+573001234568",
								  "mesaVotacion":"12",
								  "aceptaSms":true
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.numeroDocumento").value("1234567892"));

		org.junit.jupiter.api.Assertions.assertTrue(votanteRepository.findAll().stream()
				.anyMatch(votante -> votante.getNumeroDocumento().equals("1234567892")));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorCreaVotanteYLoAsignaPorDocumentoDelLider() throws Exception {
		mockMvc.perform(post("/api/votantes/administrador")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "liderDocumento":"100000001",
								  "votante":{
								    "tipoDocumento":"CC",
								    "numeroDocumento":"12004567",
								    "nombres":"Ana",
								    "apellidos":"Pérez",
								    "departamentoVotacion":"Córdoba",
								    "municipioVotacion":"Moñitos",
								    "puestoVotacion":"I.E. OBDULIO MAYO SCARPETA",
								    "direccion":"CALLE 22B N° 9-17",
								    "mesaVotacion":"15"
								  }
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.numeroDocumento").value("12004567"))
				.andExpect(jsonPath("$.data.liderId").value(primerLiderId))
				.andExpect(jsonPath("$.data.liderNombre").value("Lider Prueba"))
				.andExpect(jsonPath("$.data.puestoVotacion").value("I.E. OBDULIO MAYO SCARPETA"));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorNoPuedeAsignarVotanteAUnLiderDeOtraOrganizacion() throws Exception {
		crearLiderDeOtroAdministrador("lider-ajeno-asignacion");

		mockMvc.perform(post("/api/votantes/administrador")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "liderDocumento":"100000099",
								  "votante":{
								    "tipoDocumento":"CC",
								    "numeroDocumento":"12004568",
								    "nombres":"Otra",
								    "apellidos":"Persona",
								    "mesaVotacion":"15"
								  }
								}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void rechazaDocumentoDuplicadoConConflictoInclusoEntreLideres() throws Exception {
		crearVotante("88888888");

		mockMvc.perform(post("/api/votantes")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"tipoDocumento":"CC","numeroDocumento":"88888888","nombres":"Otra","apellidos":"Persona","mesaVotacion":"12"}
								""")
						.with(user("other-leader").roles("LIDER")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value(
						"Ya existe un votante con ese documento en su organización."));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void documentosDeVotantesSeAislanPorAdministradorEnConsultasYDuplicidad() throws Exception {
		Long votantePropioId = crearVotante("81818181");
		Long liderAjenoId = crearLiderDeOtroAdministrador("lider-ajeno-duplicado");
		String respuestaAjena = mockMvc.perform(post("/api/votantes")
						.with(user("lider-ajeno-duplicado").roles("LIDER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"tipoDocumento":"CC","numeroDocumento":"81818181","nombres":"Persona",
								 "apellidos":"De otra organización","mesaVotacion":"20"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.liderId").value(liderAjenoId))
				.andReturn().getResponse().getContentAsString();
		Long votanteAjenoId = new com.fasterxml.jackson.databind.ObjectMapper()
				.readTree(respuestaAjena).path("data").path("id").asLong();

		mockMvc.perform(get("/api/votantes?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].id").value(votantePropioId));
		mockMvc.perform(get("/api/votantes/{id}", votanteAjenoId))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/votantes/documento/{documento}", "81818181"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(votantePropioId));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorFiltraVotantesPorDocumentoDeLiderEnSuOrganizacion() throws Exception {
		crearVotante("81810001");
		mockMvc.perform(post("/api/votantes")
						.with(user("other-leader").roles("LIDER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"tipoDocumento":"CC","numeroDocumento":"81810002","nombres":"Otra",
								 "apellidos":"Persona","mesaVotacion":"12"}
								"""))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/votantes?page=0&size=10&liderDocumento=100000002"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(1))
				.andExpect(jsonPath("$.data.content[0].numeroDocumento").value("81810002"))
				.andExpect(jsonPath("$.data.content[0].liderId").value(segundoLiderId));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void listarVotantesMuestraPrimeroElUltimoAgregado() throws Exception {
		Long primerVotanteId = crearVotante("81810011");
		Long ultimoVotanteId = crearVotante("81810012");

		mockMvc.perform(get("/api/votantes?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].id").value(ultimoVotanteId))
				.andExpect(jsonPath("$.data.content[1].id").value(primerVotanteId));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorNoPuedeFiltrarPorDocumentoDeLiderDeOtraOrganizacion() throws Exception {
		crearLiderDeOtroAdministrador("lider-ajeno-filtro");

		mockMvc.perform(get("/api/votantes?page=0&size=10&liderDocumento=100000099"))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderNoPuedeConsultarRegistrosDeOtroLider() throws Exception {
		Long votanteId = crearVotante("77777777");

		mockMvc.perform(get("/api/votantes/{id}", votanteId)
						.with(user("other-leader").roles("LIDER")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminPuedeTransferirVotanteYQuedaHistorialAuditado() throws Exception {
		Long votanteId = crearVotante("66666666");

		mockMvc.perform(put("/api/votantes/{id}/lider", votanteId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"liderDocumento":"100000002","motivo":"Reorganización territorial"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.liderId").value(segundoLiderId));

		org.junit.jupiter.api.Assertions.assertEquals(1, historialRepository.count());
		org.junit.jupiter.api.Assertions.assertTrue(auditoriaRepository.count() >= 2);
		mockMvc.perform(get("/api/votantes/{id}/historial-asignaciones", votanteId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].liderAnterior").value("Lider Prueba"))
				.andExpect(jsonPath("$.data[0].liderNuevo").value("Lider Prueba"))
				.andExpect(jsonPath("$.data[0].motivo").value("Reorganización territorial"))
				.andExpect(jsonPath("$.data[0].fecha").isNotEmpty())
				.andExpect(jsonPath("$.data[0].id").doesNotExist())
				.andExpect(jsonPath("$.data[0].votanteId").doesNotExist())
				.andExpect(jsonPath("$.data[0].usuarioId").doesNotExist())
				.andExpect(jsonPath("$.data[0].username").doesNotExist());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorNoPuedeReasignarAVotanteAUnLiderDeOtraOrganizacionPorDocumento() throws Exception {
		Long votanteId = crearVotante("66660000");
		crearLiderDeOtroAdministrador("lider-ajeno-transferencia");

		mockMvc.perform(put("/api/votantes/{id}/lider", votanteId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"liderDocumento":"100000099","motivo":"Cambio de responsable"}
								"""))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.success").value(false));
		org.junit.jupiter.api.Assertions.assertEquals(primerLiderId,
				votanteRepository.findById(votanteId).orElseThrow().getLider().getId());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminEliminaLogicamenteVotanteYDejaDeEstarDisponible() throws Exception {
		Long votanteId = crearVotante("10101010");
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.delete("/api/votantes/{id}", votanteId))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/votantes/{id}", votanteId))
				.andExpect(status().isNotFound());
		org.junit.jupiter.api.Assertions.assertEquals(1, votanteRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(0, votanteRepository.contarVigentes(null));
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderEliminaLogicamenteSoloUnVotantePropio() throws Exception {
		Long votantePropioId = crearVotante("10101011");
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.delete("/api/votantes/{id}", votantePropioId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));
		mockMvc.perform(get("/api/votantes/{id}", votantePropioId))
				.andExpect(status().isNotFound());

		Long votanteDelOtroLiderId = crearVotante("10101012");
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.delete("/api/votantes/{id}", votanteDelOtroLiderId)
						.with(user("other-leader").roles("LIDER")))
				.andExpect(status().isNotFound());
		org.junit.jupiter.api.Assertions.assertEquals(1, votanteRepository.contarVigentes(null));
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderNoPuedeTransferirVotante() throws Exception {
		Long votanteId = crearVotante("55555555");
		mockMvc.perform(put("/api/votantes/{id}/lider", votanteId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"liderDocumento":"100000002","motivo":"Intento"}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void dashboardAdminSoloIncluyeDatosDeSusCabeceras() throws Exception {
		crearVotante("44444444");
		crearOrganizacionDeOtroAdministradorConVotante("99990000");
		mockMvc.perform(get("/api/dashboard/admin"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalCabeceras").value(1))
				.andExpect(jsonPath("$.data.totalLideres").value(2))
				.andExpect(jsonPath("$.data.totalVotantes").value(1))
				.andExpect(jsonPath("$.data.registrosHoy").value(1))
				.andExpect(jsonPath("$.data.porCabecera.length()").value(1))
				.andExpect(jsonPath("$.data.porCabecera[0].nombre").value("Centro"))
				.andExpect(jsonPath("$.data.porCabecera[0].total").value(1))
				.andExpect(jsonPath("$.data.porLider.length()").value(2));
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void dashboardLiderSoloIncluyeSusPropiasEstadisticas() throws Exception {
		crearVotante("33333333");
		mockMvc.perform(get("/api/dashboard/lider"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalVotantes").value(1))
				.andExpect(jsonPath("$.data.liderId").value(primerLiderId))
				.andExpect(jsonPath("$.data.cabeceraNombre").value("Centro"));
		mockMvc.perform(get("/api/dashboard/admin"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void auditoriaEsSoloLecturaYRestringidaAAdmin() throws Exception {
		crearVotante("22222222");
		Usuario adminActual = usuarioRepository.findByUsername("test-admin").orElseThrow();
		java.time.LocalDateTime ahora = java.time.LocalDateTime.now();
		auditoriaRepository.save(nuevaAuditoria(adminActual, "Acción antigua", ahora.minusDays(1)));
		auditoriaRepository.save(nuevaAuditoria(adminActual, "Acción reciente", ahora.plusMinutes(1)));
		Usuario otroAdmin = usuarioRepository.save(nuevoUsuario("admin-auditoria-ajena", Rol.ADMIN));
		auditoriaRepository.save(nuevaAuditoria(otroAdmin, "Registro ajeno", ahora.plusDays(1)));
		mockMvc.perform(get("/api/auditoria?page=0&size=10&entidad=VOTANTE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(3))
				.andExpect(jsonPath("$.data.content[0].descripcion").value("Acción reciente"))
				.andExpect(jsonPath("$.data.content[1].descripcion").value("Se registró un posible votante."))
				.andExpect(jsonPath("$.data.content[2].descripcion").value("Acción antigua"));
		mockMvc.perform(post("/api/auditoria")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isMethodNotAllowed());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorDescargaPlantillaConColumnasObligatorias() throws Exception {
		var response = mockMvc.perform(get("/api/votantes/importaciones/plantilla"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.content().contentTypeCompatibleWith(
								"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("Content-Disposition",
								"attachment; filename=\"plantilla_votantes.xlsx\""))
				.andReturn().getResponse();

		try (var workbook = WorkbookFactory.create(
				new ByteArrayInputStream(response.getContentAsByteArray()))) {
			var header = workbook.getSheetAt(0).getRow(0);
			org.junit.jupiter.api.Assertions.assertEquals(
					java.util.List.of("tipoDocumento", "numeroDocumento", "nombres", "apellidos", "mesaVotacion"),
					java.util.stream.IntStream.range(0, header.getPhysicalNumberOfCells())
							.mapToObj(index -> header.getCell(index).getStringCellValue())
							.toList());
		}
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void administradorDescargaVotantesEnHojasSeparadasPorCabecera() throws Exception {
		Long votanteCentroId = crearVotante("0012345678");
		var votanteCentro = votanteRepository.findById(votanteCentroId).orElseThrow();
		votanteCentro.setNombres("Ana");
		votanteCentro.setApellidos("Pérez");
		votanteCentro.setTelefono("+573137876062");
		votanteCentro.setPuestoVotacion("Escuela central");
		votanteCentro.setMesaVotacion("07");
		votanteRepository.save(votanteCentro);

		Usuario administrador = usuarioRepository.findByUsername("test-admin").orElseThrow();
		Cabecera cabeceraNorte = new Cabecera();
		cabeceraNorte.setNombre("Norte");
		cabeceraNorte.setEstado(EstadoCabecera.ACTIVA);
		cabeceraNorte.setUsuario(administrador);
		cabeceraNorte = cabeceraRepository.save(cabeceraNorte);
		Usuario usuarioLiderNorte = usuarioRepository.save(nuevoUsuario("lider-norte-export", Rol.LIDER));
		Lider liderNorte = liderRepository.save(nuevoLider(usuarioLiderNorte, cabeceraNorte, "100000010"));

		com.campania.entity.Votante votanteNorte = new com.campania.entity.Votante();
		votanteNorte.setTipoDocumento(TipoDocumento.CC);
		votanteNorte.setNumeroDocumento("0098765432");
		votanteNorte.setNombres("Luis");
		votanteNorte.setApellidos("Gómez");
		votanteNorte.setTelefono("3001234567");
		votanteNorte.setPuestoVotacion("Colegio norte");
		votanteNorte.setMesaVotacion("12");
		votanteNorte.setEstado(com.campania.entity.EstadoVotante.CONFIRMADO);
		votanteNorte.setLider(liderNorte);
		votanteNorte.setAdministradorId(administrador.getId());
		votanteRepository.save(votanteNorte);

		var response = mockMvc.perform(get("/api/votantes/exportar"))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.content().contentTypeCompatibleWith(
								"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("Content-Disposition",
								"attachment; filename=\"votantes_por_cabecera.xlsx\""))
				.andReturn().getResponse();

		try (var workbook = WorkbookFactory.create(new ByteArrayInputStream(response.getContentAsByteArray()))) {
			org.junit.jupiter.api.Assertions.assertEquals(2, workbook.getNumberOfSheets());
			var centro = workbook.getSheet("Centro");
			org.junit.jupiter.api.Assertions.assertNotNull(centro);
			org.junit.jupiter.api.Assertions.assertEquals(
					java.util.List.of("Documento", "Nombre", "Apellido", "Teléfono", "Puesto de votación", "Mesa"),
					java.util.stream.IntStream.range(0, 6)
							.mapToObj(index -> centro.getRow(0).getCell(index).getStringCellValue())
							.toList());
			org.junit.jupiter.api.Assertions.assertEquals("0012345678",
					centro.getRow(1).getCell(0).getStringCellValue());
			org.junit.jupiter.api.Assertions.assertEquals("+573137876062",
					centro.getRow(1).getCell(3).getStringCellValue());
			org.junit.jupiter.api.Assertions.assertEquals("Escuela central",
					centro.getRow(1).getCell(4).getStringCellValue());
			org.junit.jupiter.api.Assertions.assertEquals("07",
					centro.getRow(1).getCell(5).getStringCellValue());

			var norte = workbook.getSheet("Norte");
			org.junit.jupiter.api.Assertions.assertNotNull(norte);
			org.junit.jupiter.api.Assertions.assertEquals("0098765432",
					norte.getRow(1).getCell(0).getStringCellValue());
			org.junit.jupiter.api.Assertions.assertEquals("Luis",
					norte.getRow(1).getCell(1).getStringCellValue());
		}
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderPuedeDescargarPlantilla() throws Exception {
		mockMvc.perform(get("/api/votantes/importaciones/plantilla"))
				.andExpect(status().isOk());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void previewImportacionDetectaDuplicadosAntesDeGuardar() throws Exception {
		MockMultipartFile archivo = crearArchivoCsv("""
				tipoDocumento,numeroDocumento,nombres,apellidos,mesaVotacion
				CC,12345678,Ana,Gómez,12
				CC,12345678,Otra,Persona,12
				""");

		mockMvc.perform(multipart("/api/votantes/importaciones/validar")
						.file(archivo)
						.param("liderId", primerLiderId.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalFilas").value(2))
				.andExpect(jsonPath("$.data.filasValidas").value(1))
				.andExpect(jsonPath("$.data.filasRechazadas").value(1))
				.andExpect(jsonPath("$.data.errores[0].fila").value(3));
		org.junit.jupiter.api.Assertions.assertEquals(0, votanteRepository.count());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void descargaReporteCsvDeFilasRechazadas() throws Exception {
		MockMultipartFile archivo = crearArchivoCsv("""
				tipoDocumento,numeroDocumento,nombres,apellidos,mesaVotacion
				CC,12345678,Ana,Gómez,12
				CC,12345678,Otra,Persona,12
				""");

		mockMvc.perform(multipart("/api/votantes/importaciones/reporte-errores")
						.file(archivo)
						.param("liderId", primerLiderId.toString()))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.content().contentTypeCompatibleWith("text/csv"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.header().string("Content-Disposition", "attachment; filename=\"errores-importacion.csv\""))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
						.content().string(org.hamcrest.Matchers.containsString("Documento duplicado dentro del archivo.")));
		org.junit.jupiter.api.Assertions.assertEquals(0, votanteRepository.count());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminImportaFilasValidasYDevuelveErroresRechazados() throws Exception {
		MockMultipartFile archivo = crearArchivoCsv("""
				tipoDocumento,numeroDocumento,nombres,apellidos,departamento,municipio,puesto,direccion,mesaVotacion
				CC,12121212,Ana,Gómez,Córdoba,Moñitos,I.E. OBDULIO MAYO SCARPETA,CALLE 22B N° 9-17,12
				CC,12121212,Otra,Persona,Córdoba,Moñitos,I.E. OBDULIO MAYO SCARPETA,CALLE 22B N° 9-17,12
				""");

		mockMvc.perform(multipart("/api/votantes/importaciones")
						.file(archivo)
						.param("liderId", primerLiderId.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalFilas").value(2))
				.andExpect(jsonPath("$.data.importados").value(1))
				.andExpect(jsonPath("$.data.rechazados").value(1));
		org.junit.jupiter.api.Assertions.assertEquals(1, votanteRepository.count());
		com.campania.entity.Votante importado = votanteRepository.findAll().get(0);
		org.junit.jupiter.api.Assertions.assertEquals("Córdoba", importado.getDepartamentoVotacion());
		org.junit.jupiter.api.Assertions.assertEquals("Moñitos", importado.getMunicipioVotacion());
		org.junit.jupiter.api.Assertions.assertEquals("I.E. OBDULIO MAYO SCARPETA", importado.getPuestoVotacion());
		org.junit.jupiter.api.Assertions.assertEquals("CALLE 22B N° 9-17", importado.getDireccion());
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderPuedeImportarVotantesSoloParaSiMismo() throws Exception {
		MockMultipartFile archivo = crearArchivoCsv("""
				tipoDocumento,numeroDocumento,nombres,apellidos,mesaVotacion
				CC,88888888,Ana,Gómez,12
				""");
		mockMvc.perform(multipart("/api/votantes/importaciones/validar")
						.file(archivo))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.filasValidas").value(1));

		mockMvc.perform(multipart("/api/votantes/importaciones")
						.file(archivo))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.importados").value(1));

		org.junit.jupiter.api.Assertions.assertEquals(1, votanteRepository.count());
		org.junit.jupiter.api.Assertions.assertEquals(primerLiderId,
				votanteRepository.findAll().get(0).getLider().getId());
	}

	@Test
	@WithMockUser(username = "test-leader", roles = "LIDER")
	void liderNoPuedeImportarVotantesParaOtroLider() throws Exception {
		mockMvc.perform(multipart("/api/votantes/importaciones/validar")
						.file(crearArchivoCsv("""
								tipoDocumento,numeroDocumento,nombres,apellidos,mesaVotacion
								CC,88888889,Ana,Gómez,12
								"""))
						.param("liderId", segundoLiderId.toString()))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "test-admin", roles = "ADMIN")
	void adminPuedeCrearOtroAdministradorPeroNoConsultarNiAdministrarSuCuenta() throws Exception {
		String response = mockMvc.perform(post("/api/usuarios/administradores")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"nombres":"Nueva","apellidos":"Administradora","username":"admin-nueva",
								 "password":"UnaClaveSegura123","email":"admin@example.com"}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.rol").value("ADMIN"))
				.andExpect(jsonPath("$.data.passwordHash").doesNotExist())
				.andReturn().getResponse().getContentAsString();
		Long usuarioId = new com.fasterxml.jackson.databind.ObjectMapper()
				.readTree(response).path("data").path("id").asLong();

		mockMvc.perform(get("/api/usuarios?page=0&size=10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalElements").value(3));
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.patch("/api/usuarios/{id}/estado", usuarioId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"estado\":\"INACTIVO\"}"))
				.andExpect(status().isNotFound());
	}

	private Long crearVotante(String documento) throws Exception {
		String response = mockMvc.perform(post("/api/votantes")
						.with(user("test-leader").roles("LIDER"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"tipoDocumento":"CC","numeroDocumento":"%s","nombres":"Juan","apellidos":"Pérez","mesaVotacion":"12"}
								""".formatted(documento)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String id = new com.fasterxml.jackson.databind.ObjectMapper()
				.readTree(response).path("data").path("id").asText();
		return Long.valueOf(id);
	}

	private Long crearOrganizacionDeOtroAdministradorConVotante(String documento) {
		Usuario otroAdmin = usuarioRepository.save(nuevoUsuario("otro-admin-dashboard", Rol.ADMIN));
		Cabecera otraCabecera = new Cabecera();
		otraCabecera.setNombre("Cabecera ajena");
		otraCabecera.setEstado(EstadoCabecera.ACTIVA);
		otraCabecera.setUsuario(otroAdmin);
		otraCabecera = cabeceraRepository.save(otraCabecera);

		Usuario usuarioOtroLider = usuarioRepository.save(nuevoUsuario("lider-ajeno-dashboard", Rol.LIDER));
		Lider otroLider = nuevoLider(usuarioOtroLider, otraCabecera, "100000003");
		otroLider = liderRepository.save(otroLider);

		com.campania.entity.Votante otroVotante = new com.campania.entity.Votante();
		otroVotante.setTipoDocumento(TipoDocumento.CC);
		otroVotante.setNumeroDocumento(documento);
		otroVotante.setNombres("Votante");
		otroVotante.setApellidos("Ajeno");
		otroVotante.setMesaVotacion("20");
		otroVotante.setEstado(com.campania.entity.EstadoVotante.CONFIRMADO);
		otroVotante.setLider(otroLider);
		otroVotante.setAdministradorId(otroAdmin.getId());
		return votanteRepository.save(otroVotante).getId();
	}

	private Long crearLiderDeOtroAdministrador(String username) {
		Usuario otroAdmin = usuarioRepository.save(nuevoUsuario(username + "-admin", Rol.ADMIN));
		Cabecera otraCabecera = new Cabecera();
		otraCabecera.setNombre("Cabecera " + username);
		otraCabecera.setEstado(EstadoCabecera.ACTIVA);
		otraCabecera.setUsuario(otroAdmin);
		otraCabecera = cabeceraRepository.save(otraCabecera);
		Usuario usuarioOtroLider = usuarioRepository.save(nuevoUsuario(username, Rol.LIDER));
		return liderRepository.save(nuevoLider(usuarioOtroLider, otraCabecera, "100000099")).getId();
	}

	private com.campania.entity.Auditoria nuevaAuditoria(Usuario usuario, String descripcion,
			java.time.LocalDateTime fecha) {
		com.campania.entity.Auditoria auditoria = new com.campania.entity.Auditoria();
		auditoria.setUsuario(usuario);
		auditoria.setAccion(com.campania.entity.AccionAuditoria.CREAR);
		auditoria.setEntidad("VOTANTE");
		auditoria.setEntidadId(987654L);
		auditoria.setDescripcion(descripcion);
		auditoria.setFecha(fecha);
		return auditoria;
	}

	private MockMultipartFile crearArchivoCsv(String contenido) {
		return new MockMultipartFile(
				"archivo",
				"votantes.csv",
				"text/csv",
				contenido.getBytes(java.nio.charset.StandardCharsets.UTF_8));
	}

	private Usuario nuevoUsuario(String username, Rol rol) {
		Usuario usuario = new Usuario();
		usuario.setNombres("Usuario");
		usuario.setApellidos("Prueba");
		usuario.setUsername(username);
		usuario.setPasswordHash("not-used-in-mock-authentication");
		usuario.setRol(rol);
		usuario.setEstado(EstadoUsuario.ACTIVO);
		return usuario;
	}

	private Lider nuevoLider(Usuario usuario, Cabecera cabecera, String documento) {
		Lider lider = new Lider();
		lider.setUsuario(usuario);
		lider.setCabecera(cabecera);
		lider.setAdministradorId(cabecera.getUsuario().getId());
		lider.setNombres("Lider");
		lider.setApellidos("Prueba");
		lider.setDocumento(documento);
		lider.setEstado(EstadoLider.ACTIVO);
		return lider;
	}
}
