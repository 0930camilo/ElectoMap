package com.campania.ai.dto;

import jakarta.validation.constraints.Size;

public record ConversationCreateRequest(@Size(max = 160) String title) {
}
