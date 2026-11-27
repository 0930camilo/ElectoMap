package com.campania.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CompareChartRequest(
		@NotEmpty @Size(min = 2, max = 10) List<@NotBlank @Size(max = 100) String> municipios
) {
}
