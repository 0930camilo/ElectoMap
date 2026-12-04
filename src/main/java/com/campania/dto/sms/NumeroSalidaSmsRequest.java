package com.campania.dto.sms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NumeroSalidaSmsRequest(
		@NotBlank(message = "El número de salida es obligatorio.")
		@Size(max = 30)
		String numeroSalida
) {
}

