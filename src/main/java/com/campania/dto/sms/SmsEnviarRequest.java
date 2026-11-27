package com.campania.dto.sms;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SmsEnviarRequest(
		@NotBlank(message = "El teléfono es obligatorio.")
		@Pattern(regexp = "\\+[1-9]\\d{7,14}",
				message = "El teléfono debe estar en formato internacional E.164.")
		String telefono,
		@AssertTrue(message = "Debes confirmar que el destinatario autorizó recibir mensajes.")
		boolean consentimientoConfirmado
) {
}
