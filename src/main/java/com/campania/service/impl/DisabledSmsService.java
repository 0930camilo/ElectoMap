package com.campania.service.impl;

import com.campania.service.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Slf4j
@ConditionalOnProperty(name = "app.sms.enabled", havingValue = "false", matchIfMissing = true)
public class DisabledSmsService implements SmsService {

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion) {
		log.warn("SMS desactivado; configure app.sms.enabled y las credenciales del proveedor para habilitarlo.");
	}

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion, String frase) {
		log.warn("SMS desactivado; configure app.sms.enabled y las credenciales del proveedor para habilitarlo.");
	}

	@Override
	public void enviarAgradecimiento(String telefono, String nombreOrganizacion, String frase, String redesSociales) {
		log.warn("SMS desactivado; configure app.sms.enabled y las credenciales del proveedor para habilitarlo.");
	}

	@Override
	public void enviarAgradecimiento(Long administradorId, String telefono, String nombreOrganizacion,
			String frase, String redesSociales) {
		log.warn("SMS desactivado; configure app.sms.enabled y las credenciales del proveedor para habilitarlo.");
	}

	@Override
	public void enviarSmsPrueba(String telefono) {
		throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
				"El envío de SMS está desactivado.");
	}

	@Override
	public void enviarMensaje(String telefono, String mensaje) {
		throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
				"El envío de SMS está desactivado.");
	}

	@Override
	public void enviarMensajePrueba(String telefono) {
		throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
				"El envío de SMS está desactivado.");
	}

	@Override
	public void enviarMensaje(Long administradorId, String telefono, String mensaje) {
		throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
				"El envío de SMS está desactivado.");
	}
}