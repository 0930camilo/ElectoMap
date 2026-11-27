package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.chat.ChatRequest;
import com.campania.dto.chat.ChatResponse;
import com.campania.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

	private final ChatService chatService;

	@PostMapping
	public ResponseEntity<ApiResponse<ChatResponse>> preguntar(@Valid @RequestBody ChatRequest request) {
		return ResponseEntity.ok(ApiResponse.success("Consulta atendida.",
				chatService.responder(request.mensaje())));
	}
}
