package com.campania.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
		Long conversationId,
		@NotBlank @Size(max = 1000) String question
) {
}
