package com.campania.dto.sms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CodigoSmsRequest(
		@NotBlank(message = "El código SMS es obligatorio.")
		@Size(max = 12)
		String codigo
) {
}

