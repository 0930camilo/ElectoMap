package com.campania.service.impl;

import com.campania.entity.Usuario;
import com.campania.repository.UsuarioRepository;
import com.campania.service.SmsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
@ConditionalOnProperty(name = "app.sms.enabled", havingValue = "true")
public class SmsGatewayService implements SmsService {

	private final RestTemplate restTemplate;
	private final String gatewayUrl;
	private final String username;
	private final String password;
	private final UsuarioRepository usuarioRepository;

	@Autowired
	public SmsGatewayService(
			RestTemplateBuilder restTemplateBuilder,
			@Value("${app.sms.gateway.url}") String gatewayUrl,
			@Value("${app.sms.gateway.username:}") String username,
			@Value("${app.sms.gateway.password:}") String password,
			UsuarioRepository usuarioRepository
	) {
		this(restTemplateBuilder.build(), gatewayUrl, username, password, usuarioRepository);
	}

	public SmsGatewayService(RestTemplate restTemplate, String gatewayUrl, String username, String password, UsuarioRepository usuarioRepository) {
		this.restTemplate = restTemplate;
		this.gatewayUrl = gatewayUrl;
		this.username = username;
		this.password = password;
		this.usuarioRepository = usuarioRepository;
	}

	public SmsGatewayService(RestTemplate restTemplate, String gatewayUrl, String username, String password) {
		this(restTemplate, gatewayUrl, username, password, null);
	}

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion) {
		enviar(telefono, "Gracias por unirte a nuestra campaña. "
				+ "Tu apoyo es muy importante para nosotros. - Equipo de " + nombreOrganizacion);
	}

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion, String frase) {
		StringBuilder mensaje = new StringBuilder("Gracias por unirte a nuestra campaña. ")
				.append("Tu apoyo es muy importante para nosotros. - Equipo de ")
				.append(nombreOrganizacion);
		if (frase != null && !frase.isBlank()) {
			mensaje.append("\n\n").append(frase);
		}
		enviar(telefono, mensaje.toString());
	}

	@Override
	public void enviarSmsPrueba(String telefono) {
		enviar(telefono, "SMS de prueba de ElectoMap. Si recibiste este mensaje, la integración funciona.");
	}

	@Override
	public void enviarMensaje(String telefono, String mensaje) {
		enviar(telefono, mensaje);
	}

	@Override
	public void enviarMensajePrueba(String telefono) {
		enviarSmsPrueba(telefono);
	}

	private void enviar(String telefono, String mensaje) {
		if (gatewayUrl.isBlank() || username.isBlank() || password.isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Falta configurar el endpoint o las credenciales del servicio de SMS.");
		}

		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		form.add("PHONE", telefono);
		form.add("MESSAGE", mensaje);
		HttpHeaders headers = new HttpHeaders();
		headers.setBasicAuth(username, password);
		headers.setContentType(MediaType.MULTIPART_FORM_DATA);
		HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(form, headers);

		try {
			Object response = restTemplate.postForObject(gatewayUrl, request, Object.class);
			if (!(response instanceof Map<?, ?> body)
					|| !"success".equalsIgnoreCase(String.valueOf(body.get("status")))) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
						"El servicio de SMS no confirmó el envío.");
			}
		} catch (RestClientResponseException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"El servicio de SMS rechazó el envío.", exception);
		} catch (RestClientException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"No fue posible comunicarse con el servicio de SMS.", exception);
		}
	}

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion, String frase, String redesSociales) {
		StringBuilder mensaje = new StringBuilder("Gracias por unirte a nuestra campaña. ")
				.append("Tu apoyo es muy importante para nosotros. - Equipo de ")
				.append(nombreOrganizacion);
		if (frase != null && !frase.isBlank()) mensaje.append("\n\n").append(frase);
		if (redesSociales != null && !redesSociales.isBlank()) mensaje.append("\n\n").append(redesSociales);
		enviar(telefono, mensaje.toString());
	}

	@Override
	public void enviarMensaje(Long administradorId, String telefono, String mensaje) {
		enviarPorAdministrador(administradorId, telefono, mensaje);
	}

	private void enviarPorAdministrador(Long administradorId, String telefono, String mensaje) {
		if (administradorId == null || usuarioRepository == null) {
			enviar(telefono, mensaje);
			return;
		}
		Usuario administrador = usuarioRepository.findById(administradorId).orElse(null);
		if (administrador == null) {
			enviar(telefono, mensaje);
			return;
		}
		if (gatewayUrl.isBlank() || username.isBlank() || password.isBlank()) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"Falta configurar el endpoint o las credenciales del servicio de SMS.");
		}
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		form.add("PHONE", telefono);
		form.add("MESSAGE", mensaje);
		form.add("ADMIN_ID", administradorId.toString());
		if (administrador.getCodigoVinculacionSms() != null && !administrador.getCodigoVinculacionSms().isBlank()) {
			form.add("SMS_CODE", administrador.getCodigoVinculacionSms());
		}
		if (administrador.getNumeroSalidaSms() != null && !administrador.getNumeroSalidaSms().isBlank()) {
			form.add("SMS_NUMBER", administrador.getNumeroSalidaSms());
		}
		enviarFormulario(form);
	}

	private void enviarFormulario(MultiValueMap<String, Object> form) {
		HttpHeaders headers = new HttpHeaders();
		headers.setBasicAuth(username, password);
		headers.setContentType(MediaType.MULTIPART_FORM_DATA);
		HttpEntity<MultiValueMap<String, Object>> request = new HttpEntity<>(form, headers);
		try {
			Object response = restTemplate.postForObject(gatewayUrl, request, Object.class);
			if (!(response instanceof Map<?, ?> body)
					|| !"success".equalsIgnoreCase(String.valueOf(body.get("status")))) {
				throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
						"El servicio de SMS no confirmó el envío.");
			}
		} catch (RestClientResponseException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"El servicio de SMS rechazó el envío.", exception);
		} catch (RestClientException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"No fue posible comunicarse con el servicio de SMS.", exception);
		}
	}

	@Override
	public void enviarAgradecimiento(Long administradorId, String telefono, String nombreOrganizacion,
			String frase, String redesSociales) {
		StringBuilder mensaje = new StringBuilder("Gracias por unirte a nuestra campaña. ")
				.append("Tu apoyo es muy importante para nosotros. - Equipo de ")
				.append(nombreOrganizacion);
		if (frase != null && !frase.isBlank()) mensaje.append("\n\n").append(frase);
		if (redesSociales != null && !redesSociales.isBlank()) mensaje.append("\n\n").append(redesSociales);
		enviarPorAdministrador(administradorId, telefono, mensaje.toString());
	}
}