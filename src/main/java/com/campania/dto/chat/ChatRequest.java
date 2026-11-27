package com.campania.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
		@NotBlank(message = "Escribe una pregunta para el asistente.")
		@Size(max = 500, message = "La pregunta no puede superar 500 caracteres.")
		String mensaje
) {
}
