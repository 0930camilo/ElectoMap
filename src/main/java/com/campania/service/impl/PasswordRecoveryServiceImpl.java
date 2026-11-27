package com.campania.service.impl;

import com.campania.entity.PasswordRecoveryToken;
import com.campania.entity.Usuario;
import com.campania.exception.InvalidPasswordRecoveryTokenException;
import com.campania.exception.PasswordRecoveryEmailException;
import com.campania.repository.PasswordRecoveryTokenRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.service.PasswordRecoveryEmailService;
import com.campania.service.PasswordRecoveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordRecoveryServiceImpl implements PasswordRecoveryService {

	private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(20);
	private static final SecureRandom SECURE_RANDOM = new SecureRandom();

	private final UsuarioRepository usuarioRepository;
	private final PasswordRecoveryTokenRepository tokenRepository;
	private final PasswordRecoveryEmailService emailService;
	private final PasswordEncoder passwordEncoder;

	@Value("${app.frontend-url:http://localhost:3000}")
	private String frontendUrl;

	@Override
	@Transactional
	public void requestRecovery(String email) {
		Usuario usuario = usuarioRepository.findFirstByEmailIgnoreCase(email.trim()).orElse(null);
		if (usuario == null) {
			return;
		}

		String rawToken = createToken();
		PasswordRecoveryToken token = new PasswordRecoveryToken();
		token.setTokenHash(hashToken(rawToken));
		token.setUsuario(usuario);
		token.setExpiresAt(Instant.now().plus(TOKEN_LIFETIME));
		token.setUsed(false);
		tokenRepository.save(token);

		String recoveryLink = UriComponentsBuilder.fromUriString(frontendUrl.replaceAll("/+$", ""))
				.path("/restablecer-contrasena")
				.queryParam("token", rawToken)
				.build()
				.encode()
				.toUriString();
		try {
			emailService.sendRecoveryEmail(email.trim(), recoveryLink);
		} catch (PasswordRecoveryEmailException exception) {
			tokenRepository.delete(token);
			log.error("Could not send password recovery email for userId={}", usuario.getId());
		}
	}

	@Override
	@Transactional
	public void resetPassword(String rawToken, String nuevaClave) {
		PasswordRecoveryToken token = tokenRepository.findByTokenHashForUpdate(hashToken(rawToken))
				.filter(stored -> !stored.isUsed() && stored.getExpiresAt().isAfter(Instant.now()))
				.orElseThrow(InvalidPasswordRecoveryTokenException::new);

		Usuario usuario = token.getUsuario();
		usuario.setPasswordHash(passwordEncoder.encode(nuevaClave));
		token.setUsed(true);
		usuarioRepository.save(usuario);
		tokenRepository.save(token);
	}

	private String createToken() {
		byte[] bytes = new byte[32];
		SECURE_RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String hashToken(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}
}
