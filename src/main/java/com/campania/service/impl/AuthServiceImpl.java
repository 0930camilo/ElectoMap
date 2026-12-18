package com.campania.service.impl;

import com.campania.dto.auth.LoginRequest;
import com.campania.dto.auth.LoginResponse;
import com.campania.dto.auth.LoginResult;
import com.campania.entity.Usuario;
import com.campania.repository.UsuarioRepository;
import com.campania.security.JwtService;
import com.campania.security.LoginFailedException;
import com.campania.security.InactiveAccountException;
import com.campania.security.UsuarioPrincipal;
import com.campania.service.AuthService;
import com.campania.service.AuditoriaService;
import com.campania.service.FraseLiderService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AccountExpiredException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import com.campania.repository.LiderRepository;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

	private final AuthenticationManager authenticationManager;
	private final UsuarioRepository usuarioRepository;
	private final JwtService jwtService;
	private final AuditoriaService auditoriaService;
	private final LoginAttemptService loginAttemptService;
	private final FraseLiderService fraseLiderService;
	private final LiderRepository liderRepository;

	@Override
	public LoginResult login(LoginRequest request, String clientIp) {
		loginAttemptService.assertAllowed(request.username(), clientIp);
		Authentication authentication;
		try {
			authentication = authenticationManager.authenticate(
					UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
		} catch (DisabledException exception) {
			throw new InactiveAccountException(exception.getMessage());
		} catch (BadCredentialsException | LockedException
				 | AccountExpiredException | CredentialsExpiredException exception) {
			int remainingAttempts = loginAttemptService.recordFailure(request.username(), clientIp);
			throw new LoginFailedException(remainingAttempts);
		} catch (InternalAuthenticationServiceException exception) {
			if (exception.getCause() instanceof DisabledException disabledException) {
				throw new InactiveAccountException(disabledException.getMessage());
			}
			throw exception;
		} catch (AuthenticationException exception) {
			throw exception;
		}
		int remainingAttempts = loginAttemptService.reset(request.username());
		UsuarioPrincipal principal = (UsuarioPrincipal) authentication.getPrincipal();
		Usuario usuario = usuarioRepository.findById(principal.getId())
				.orElseThrow(() -> new IllegalStateException("El usuario autenticado ya no existe."));

		String token = jwtService.generateToken(principal, usuario.getRol());
		auditoriaService.registrarLogin(usuario);
		Long administradorId = usuario.getRol() == com.campania.entity.Rol.ADMIN
				? usuario.getId()
				: liderRepository.findByUsuario_Id(usuario.getId())
						.map(com.campania.entity.Lider::getAdministradorId).orElse(null);
		String frase = administradorId != null ? fraseLiderService.obtenerFraseAleatoria(administradorId) : null;
		LoginResponse response = new LoginResponse(token, "Bearer",
				new LoginResponse.AuthenticatedUser(usuario.getId(), usuario.getUsername(), usuario.getRol()), frase);
		return new LoginResult(response, remainingAttempts);
	}
}
