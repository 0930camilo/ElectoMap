package com.campania.dto.sms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SmsPruebaRequest(
		@NotBlank(message = "El teléfono es obligatorio.")
		@Pattern(regexp = "\\+[1-9]\\d{7,14}",
				message = "El teléfono debe estar en formato internacional E.164.")
		@Size(max = 16, message = "El teléfono debe estar en formato internacional E.164.")
		String telefono
) {
}
