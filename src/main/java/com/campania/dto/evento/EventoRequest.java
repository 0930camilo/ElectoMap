package com.campania.dto.evento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record EventoRequest(
		@NotBlank(message = "El título del evento es obligatorio.")
		@Size(max = 150, message = "El título no puede superar 150 caracteres.")
		String titulo,
		@NotBlank(message = "El tipo de evento es obligatorio.")
		@Size(max = 50, message = "El tipo no puede superar 50 caracteres.")
		String tipo,
		@Size(max = 1000, message = "La descripción no puede superar 1000 caracteres.")
		String descripcion,
		@NotNull(message = "La fecha y hora del evento son obligatorias.")
		LocalDateTime fechaHora,
		@NotBlank(message = "El lugar del evento es obligatorio.")
		@Size(max = 250, message = "El lugar no puede superar 250 caracteres.")
		String lugar,
		Long fraseLiderId
) {
}