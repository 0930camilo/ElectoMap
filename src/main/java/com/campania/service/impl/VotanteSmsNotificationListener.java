package com.campania.service.impl;

import com.campania.service.FraseLiderService;
import com.campania.service.SmsService;
import com.campania.service.VotanteRegistradoEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class VotanteSmsNotificationListener {

	private final SmsService smsService;
	private final FraseLiderService fraseLiderService;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void enviarAgradecimiento(VotanteRegistradoEvent event) {
		try {
			String frase = fraseLiderService.obtenerFraseAleatoria(event.administradorId());
			log.info("SMS bienvenida administrador={} fraseSeleccionada={}", event.administradorId(), frase);
			if (frase == null || frase.isBlank()) {
				smsService.enviarAgradecimiento(event.telefono(), event.nombreOrganizacion());
			} else {
				smsService.enviarAgradecimiento(event.telefono(), event.nombreOrganizacion(), frase);
			}
		} catch (RuntimeException exception) {
			log.warn("No se pudo enviar el SMS de agradecimiento tras registrar el posible votante: {}",
					exception.getMessage(), exception);
		}
	}
}