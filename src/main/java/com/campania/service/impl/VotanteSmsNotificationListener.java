package com.campania.service.impl;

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

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void enviarAgradecimiento(VotanteRegistradoEvent event) {
		try {
			smsService.enviarAgradecimiento(event.telefono(), event.nombreOrganizacion());
		} catch (RuntimeException exception) {
			log.warn("No se pudo enviar el SMS de agradecimiento tras registrar el posible votante: {}",
					exception.getMessage(), exception);
		}
	}
}
