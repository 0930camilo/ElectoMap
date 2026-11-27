package com.campania.ai.service;

import com.campania.ai.dto.ConversationCreateRequest;
import com.campania.ai.dto.ConversationDetailResponse;
import com.campania.ai.dto.ConversationResponse;
import com.campania.ai.dto.MessageResponse;
import com.campania.ai.entity.ChatConversation;
import com.campania.ai.entity.ChatMessage;
import com.campania.ai.repository.ChatConversationRepository;
import com.campania.ai.repository.ChatMessageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AiConversationService {

	private final ChatConversationRepository conversationRepository;
	private final ChatMessageRepository messageRepository;

	public AiConversationService(ChatConversationRepository conversationRepository,
								 ChatMessageRepository messageRepository) {
		this.conversationRepository = conversationRepository;
		this.messageRepository = messageRepository;
	}

	public ConversationResponse crear(Long userId, ConversationCreateRequest request) {
		String title = request == null || request.title() == null || request.title().isBlank()
				? "Nueva conversación" : request.title().trim();
		if (title.length() > 160) {
			title = title.substring(0, 160);
		}
		return response(conversationRepository.save(new ChatConversation(userId, title)));
	}

	public List<ConversationResponse> listar(Long userId) {
		return conversationRepository.findAllByUserIdOrderByUpdatedAtDesc(userId).stream()
				.map(AiConversationService::response).toList();
	}

	public ConversationDetailResponse consultar(Long userId, Long conversationId) {
		ChatConversation conversation = obtenerPropia(userId, conversationId);
		List<MessageResponse> messages = messageRepository
				.findAllByConversation_IdOrderByCreatedAtAsc(conversationId).stream()
				.map(message -> new MessageResponse(message.getRole(), message.getContent(), message.getCreatedAt()))
				.toList();
		return new ConversationDetailResponse(conversation.getId(), conversation.getTitle(),
				conversation.getCreatedAt(), conversation.getUpdatedAt(), messages);
	}

	@Transactional
	public void eliminar(Long userId, Long conversationId) {
		ChatConversation conversation = obtenerPropia(userId, conversationId);
		messageRepository.deleteByConversationId(conversation.getId());
		conversationRepository.delete(conversation);
	}

	ChatConversation obtenerPropia(Long userId, Long conversationId) {
		return conversationRepository.findByIdAndUserId(conversationId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"No se encontró la conversación."));
	}

	void guardarMensaje(ChatConversation conversation, String role, String content) {
		messageRepository.save(new ChatMessage(conversation, role, content));
		conversation.setUpdatedAt(java.time.LocalDateTime.now());
		conversationRepository.save(conversation);
	}

	private static ConversationResponse response(ChatConversation conversation) {
		return new ConversationResponse(conversation.getId(), conversation.getTitle(),
				conversation.getCreatedAt(), conversation.getUpdatedAt());
	}
}
