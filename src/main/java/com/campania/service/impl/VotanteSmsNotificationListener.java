package com.campania.service.impl;

import com.campania.repository.RedSocialAdministradorRepository;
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
	private final RedSocialAdministradorRepository redSocialAdministradorRepository;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void enviarAgradecimiento(VotanteRegistradoEvent event) {
		try {
			String frase = fraseLiderService.obtenerFraseAleatoria(event.administradorId());
			log.info("SMS bienvenida administrador={} fraseSeleccionada={}", event.administradorId(), frase);
			String redesSociales = redSocialAdministradorRepository
					.findAllByAdministrador_IdAndActivaTrueOrderByIdAsc(event.administradorId()).stream()
					.map(red -> red.getNombre() + ": " + red.getEnlace())
					.collect(java.util.stream.Collectors.joining("\n"));
			if (!redesSociales.isBlank()) {
				redesSociales = "Síguenos:\n" + redesSociales;
			}
			smsService.enviarAgradecimiento(event.administradorId(), event.telefono(),
					event.nombreOrganizacion(), frase, redesSociales);
		} catch (RuntimeException exception) {
			log.warn("No se pudo enviar el SMS de agradecimiento tras registrar el posible votante: {}",
					exception.getMessage(), exception);
		}
	}
}