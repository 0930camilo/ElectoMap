package com.campania.dto.cabecera;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CabeceraRequest(
		@NotBlank(message = "El nombre de la cabecera es obligatorio.")
		@Size(max = 120, message = "El nombre no puede superar 120 caracteres.")
		String nombre,
		@Size(max = 500, message = "La descripción no puede superar 500 caracteres.")
		String descripcion,
		@Size(max = 150, message = "La zona no puede superar 150 caracteres.")
		String zona,
		@NotNull(message = "La latitud de la cabecera es obligatoria.")
		@DecimalMin(value = "-90.0", message = "La latitud debe ser mayor o igual a -90.")
		@DecimalMax(value = "90.0", message = "La latitud debe ser menor o igual a 90.")
		BigDecimal latitud,
		@NotNull(message = "La longitud de la cabecera es obligatoria.")
		@DecimalMin(value = "-180.0", message = "La longitud debe ser mayor o igual a -180.")
		@DecimalMax(value = "180.0", message = "La longitud debe ser menor o igual a 180.")
		BigDecimal longitud
) {
}
