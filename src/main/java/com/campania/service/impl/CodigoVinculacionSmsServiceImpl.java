package com.campania.service.impl;

import com.campania.dto.sms.CodigoVinculacionSmsResponse;
import com.campania.dto.sms.ValidarCodigoSmsResponse;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.UsuarioRepository;
import com.campania.service.CodigoVinculacionSmsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
@Transactional
public class CodigoVinculacionSmsServiceImpl implements CodigoVinculacionSmsService {
	private final UsuarioRepository usuarioRepository;
	private final SecureRandom random = new SecureRandom();

	@Override
	public CodigoVinculacionSmsResponse generarCodigo() {
		Usuario administrador = administradorAutenticado();
		String codigo;
		do {
			StringBuilder generado = new StringBuilder();
			String caracteres = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
			for (int i = 0; i < 8; i++) {
				generado.append(caracteres.charAt(random.nextInt(caracteres.length())));
			}
			codigo = generado.toString();
		} while (usuarioRepository.findByCodigoVinculacionSms(codigo).isPresent());
		administrador.setCodigoVinculacionSms(codigo);
		usuarioRepository.save(administrador);
		return new CodigoVinculacionSmsResponse(codigo, administrador.getNumeroSalidaSms());
	}

	@Override
	public CodigoVinculacionSmsResponse configurarNumeroSalida(String numeroSalida) {
		Usuario administrador = administradorAutenticado();
		administrador.setNumeroSalidaSms(normalizarNumero(numeroSalida));
		usuarioRepository.save(administrador);
		return new CodigoVinculacionSmsResponse(administrador.getCodigoVinculacionSms(), administrador.getNumeroSalidaSms());
	}

	@Override
	@Transactional(readOnly = true)
	public ValidarCodigoSmsResponse validarCodigo(String codigo) {
		String normalizado = codigo == null ? "" : codigo.trim().toUpperCase();
		Usuario administrador = usuarioRepository.findByCodigoVinculacionSms(normalizado)
				.orElseThrow(() -> new BusinessRuleException("El código SMS no es válido."));
		if (administrador.getRol() != Rol.ADMIN) {
			throw new BusinessRuleException("El código no pertenece a un administrador.");
		}
		return new ValidarCodigoSmsResponse(administrador.getId(), normalizado, administrador.getNumeroSalidaSms());
	}

	private Usuario administradorAutenticado() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null) throw new AccessDeniedException("Se requiere autenticación.");
		Usuario usuario = usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el usuario autenticado."));
		if (usuario.getRol() != Rol.ADMIN) throw new AccessDeniedException("Esta operación requiere administrador.");
		return usuario;
	}

	private String normalizarNumero(String numero) {
		if (numero == null || numero.isBlank()) return null;
		String compacto = numero.trim().replaceAll("[\\s().-]", "");
		String digitos = compacto.replaceAll("\\D", "");
		if (digitos.matches("3\\d{9}")) return "+57" + digitos;
		if (digitos.matches("57\\d{10}")) return "+" + digitos;
		return compacto.startsWith("+") ? compacto : "+" + compacto;
	}
}

