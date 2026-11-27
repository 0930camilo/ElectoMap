package com.campania.ai.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AiRateLimitService {

	private static final int MAX_REQUESTS_PER_WINDOW = 15;
	private static final long WINDOW_SECONDS = 60;
	private final ConcurrentHashMap<Long, Window> windows = new ConcurrentHashMap<>();

	public void verificar(Long userId) {
		long now = Instant.now().getEpochSecond();
		Window window = windows.compute(userId, (id, current) ->
				current == null || now - current.startedAt >= WINDOW_SECONDS
						? new Window(now, 1)
						: new Window(current.startedAt, current.count + 1));
		if (window.count > MAX_REQUESTS_PER_WINDOW) {
			throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
					"Se alcanzó el límite temporal de consultas del asistente.");
		}
		if (windows.size() > 1000) {
			windows.entrySet().removeIf(entry -> now - entry.getValue().startedAt >= WINDOW_SECONDS);
		}
	}

	private record Window(long startedAt, int count) {
	}
}
