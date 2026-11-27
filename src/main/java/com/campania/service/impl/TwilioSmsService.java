package com.campania.service.impl;

import com.campania.service.SmsService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.sms.enabled", havingValue = "true")
public class TwilioSmsService implements SmsService {

	private final RestClient.Builder restClientBuilder;

	@Value("${app.sms.twilio.account-sid:}")
	private String accountSid;

	@Value("${app.sms.twilio.auth-token:}")
	private String authToken;

	@Value("${app.sms.twilio.from-number:}")
	private String fromNumber;

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion) {
		enviar(telefono, "Gracias por registrarte. Recibimos tu información. —Equipo de "
				+ nombreOrganizacion + ".");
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
	public void enviarPlantillaTrial(String telefono) {
		enviar(telefono, "sms_appointment_reminders");
	}

	private void enviar(String telefono, String mensaje) {
		if (accountSid.isBlank() || authToken.isBlank() || fromNumber.isBlank()) {
			throw new IllegalStateException("Falta configurar las credenciales de Twilio.");
		}

		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("To", telefono);
		form.add("From", fromNumber);
		form.add("Body", mensaje);

		try {
			restClientBuilder.build()
					.post()
					.uri("https://api.twilio.com/2010-04-01/Accounts/{accountSid}/Messages.json", accountSid)
					.headers(headers -> headers.setBasicAuth(accountSid, authToken))
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(form)
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientResponseException exception) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"Twilio rechazó el SMS. Verifica el remitente y el contenido permitido para tu cuenta.",
					exception);
		}
	}
}
