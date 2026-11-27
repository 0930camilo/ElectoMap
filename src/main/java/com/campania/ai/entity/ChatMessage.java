package com.campania.ai.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "ai_message")
public class ChatMessage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "conversation_id", nullable = false)
	private ChatConversation conversation;

	@Column(nullable = false, length = 20)
	private String role;

	@Column(nullable = false, length = 8000)
	private String content;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	public ChatMessage(ChatConversation conversation, String role, String content) {
		this.conversation = conversation;
		this.role = role;
		this.content = content;
		this.createdAt = LocalDateTime.now();
	}
}
