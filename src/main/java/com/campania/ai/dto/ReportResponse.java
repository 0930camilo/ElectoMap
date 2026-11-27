package com.campania.ai.dto;

import java.time.LocalDateTime;

public record ReportResponse(Long id, String title, LocalDateTime createdAt) {
}
