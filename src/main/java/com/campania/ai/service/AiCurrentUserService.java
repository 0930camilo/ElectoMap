package com.campania.ai.service;

import com.campania.entity.Usuario;
import com.campania.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AiCurrentUserService {

	private final UsuarioRepository usuarioRepository;

	public AiCurrentUserService(UsuarioRepository usuarioRepository) {
		this.usuarioRepository = usuarioRepository;
	}

	public Usuario obtener(UserDetails userDetails) {
		return usuarioRepository.findByUsername(userDetails.getUsername())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
						"La cuenta autenticada ya no está disponible."));
	}
}
