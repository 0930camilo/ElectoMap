package com.campania.ai.service;

import com.campania.ai.dto.AiChatRequest;
import com.campania.ai.dto.AiChatResponse;
import com.campania.ai.entity.ChatConversation;
import com.campania.ai.repository.ChatMessageRepository;
import com.campania.ai.tools.ElectoMapAiTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;

@Service
public class AiChatService {

	private static final Logger log = LoggerFactory.getLogger(AiChatService.class);
	private static final String SYSTEM_PROMPT = """
			Eres ElectoMap AI y respondes en español. Usa exclusivamente las herramientas de consulta para dar cifras.
			No inventes cifras ni presentes registros de votantes como población, censo oficial o resultados electorales.
			Los datos representan registros vigentes en ElectoMap y respetan el ámbito del usuario autenticado.
			El sistema no registra sexo o género. Si una pregunta solicita datos no disponibles, indícalo claramente.
			No solicites datos personales ni reveles información que no devuelvan las herramientas.
			""";

	private final ChatClient chatClient;
	private final ElectoMapAiTools tools;
	private final AiConversationService conversationService;
	private final ChatMessageRepository messageRepository;
	private final AiRateLimitService rateLimitService;
	private final String apiKey;

	public AiChatService(ChatClient.Builder chatClientBuilder, ElectoMapAiTools tools,
						 AiConversationService conversationService, ChatMessageRepository messageRepository,
						 AiRateLimitService rateLimitService,
						 @Value("${spring.ai.google.genai.api-key:}") String apiKey) {
		this.chatClient = chatClientBuilder.build();
		this.tools = tools;
		this.conversationService = conversationService;
		this.messageRepository = messageRepository;
		this.rateLimitService = rateLimitService;
		this.apiKey = apiKey;
	}

	public AiChatResponse responder(Long userId, String username, AiChatRequest request) {
		rateLimitService.verificar(userId);
		if (apiKey == null || apiKey.isBlank() || "electomap-ai-disabled".equals(apiKey)) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"ElectoMap AI no está configurado. Define GEMINI_API_KEY en el entorno.");
		}
		ChatConversation conversation;
		if (request.conversationId() == null) {
			Long id = conversationService.crear(userId,
					new com.campania.ai.dto.ConversationCreateRequest(request.question())).id();
			conversation = conversationService.obtenerPropia(userId, id);
		} else {
			conversation = conversationService.obtenerPropia(userId, request.conversationId());
		}

		var recentMessages = messageRepository.findTop12ByConversation_IdOrderByCreatedAtDesc(conversation.getId());
		Collections.reverse(recentMessages);
		String context = recentMessages.stream()
				.map(message -> message.getRole() + ": " + message.getContent())
				.collect(java.util.stream.Collectors.joining("\n"));
		conversationService.guardarMensaje(conversation, "USER", request.question());

		String system = context.isBlank() ? SYSTEM_PROMPT : SYSTEM_PROMPT + "\nContexto reciente:\n" + context;
		String answer;
		try {
			answer = chatClient.prompt()
					.system(system)
					.user(request.question())
					.tools(tools)
					.call()
					.content();
		} catch (ResponseStatusException exception) {
			throw exception;
		} catch (RuntimeException exception) {
			log.warn("Fallo de comunicación con el proveedor de ElectoMap AI para usuario {}", username);
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"No fue posible comunicarse con el proveedor de inteligencia artificial.");
		}
		if (answer == null || answer.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
					"El proveedor de inteligencia artificial devolvió una respuesta vacía.");
		}
		conversationService.guardarMensaje(conversation, "ASSISTANT", answer);
		return new AiChatResponse(conversation.getId(), answer);
	}
}
