package com.campania.service.impl;

import com.campania.service.LiderRegistradoEvent;
import com.campania.service.SmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class LiderSmsNotificationListener {

	private final SmsService smsService;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void enviarBienvenida(LiderRegistradoEvent event) {
		try {
			String mensaje = "Hola " + event.nombre() + ", tu registro como líder de campaña fue exitoso.\n"
					+ "Puedes iniciar sesión con estos datos:\n"
					+ "Usuario: " + event.username() + "\n"
					+ "Clave: " + event.password()
					+ "\n\nEquipo de " + event.nombreOrganizacion();
			smsService.enviarMensaje(event.administradorId(), event.telefono(), mensaje);
		} catch (RuntimeException exception) {
			log.warn("No se pudo enviar el SMS de bienvenida al líder: {}", exception.getMessage(), exception);
		}
	}
}
