package com.campania.ai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ai_report")
public class AiReport {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "user_id", nullable = false)
	private Long userId;

	@Column(nullable = false, length = 120)
	private String title;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Lob
	@Column(nullable = false)
	private byte[] pdf;

	public AiReport(Long userId, String title, byte[] pdf) {
		this.userId = userId;
		this.title = title;
		this.pdf = pdf;
		this.createdAt = LocalDateTime.now();
	}
}
