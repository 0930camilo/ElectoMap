package com.campania.service;

import com.campania.dto.chat.ChatResponse;

public interface ChatService {

	ChatResponse responder(String mensaje);
}
