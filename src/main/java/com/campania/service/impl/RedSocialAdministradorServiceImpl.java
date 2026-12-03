package com.campania.service.impl;

import com.campania.dto.redsocial.RedSocialRequest;
import com.campania.dto.redsocial.RedSocialResponse;
import com.campania.entity.RedSocialAdministrador;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.RedSocialAdministradorRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.service.RedSocialAdministradorService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RedSocialAdministradorServiceImpl implements RedSocialAdministradorService {
	private final RedSocialAdministradorRepository repository;
	private final UsuarioRepository usuarioRepository;

	@Override
	@Transactional(readOnly = true)
	public Page<RedSocialResponse> listar(Pageable pageable) {
		Usuario administrador = administradorAutenticado();
		return repository.findAllByAdministrador_Id(administrador.getId(), pageable).map(this::aResponse);
	}

	@Override
	@Transactional(readOnly = true)
	public List<RedSocialResponse> listarActivas() {
		Usuario administrador = administradorAutenticado();
		return repository.findAllByAdministrador_IdAndActivaTrueOrderByIdAsc(administrador.getId())
				.stream().map(this::aResponse).toList();
	}

	@Override
	@Transactional(readOnly = true)
	public RedSocialResponse buscarPorId(Long id) {
		Usuario administrador = administradorAutenticado();
		RedSocialAdministrador redSocial = repository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró la red social solicitada."));
		return aResponse(redSocial);
	}

	@Override
	public RedSocialResponse crear(RedSocialRequest request) {
		Usuario administrador = administradorAutenticado();
		String nombre = request.nombre().trim();
		if (repository.existsByAdministrador_IdAndNombreIgnoreCase(administrador.getId(), nombre)) {
			throw new BusinessRuleException("Ya tienes registrada una red social con ese nombre.");
		}
		validarEnlace(request.enlace());
		RedSocialAdministrador redSocial = new RedSocialAdministrador();
		redSocial.setAdministrador(administrador);
		redSocial.setNombre(nombre);
		redSocial.setEnlace(request.enlace().trim());
		redSocial.setActiva(request.activa());
		return aResponse(repository.save(redSocial));
	}

	@Override
	public RedSocialResponse actualizar(Long id, RedSocialRequest request) {
		Usuario administrador = administradorAutenticado();
		RedSocialAdministrador redSocial = repository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró la red social solicitada."));
		String nombre = request.nombre().trim();
		if (!redSocial.getNombre().equalsIgnoreCase(nombre)
				&& repository.existsByAdministrador_IdAndNombreIgnoreCase(administrador.getId(), nombre)) {
			throw new BusinessRuleException("Ya tienes registrada una red social con ese nombre.");
		}
		validarEnlace(request.enlace());
		redSocial.setNombre(nombre);
		redSocial.setEnlace(request.enlace().trim());
		redSocial.setActiva(request.activa());
		return aResponse(repository.save(redSocial));
	}

	@Override
	public void eliminar(Long id) {
		Usuario administrador = administradorAutenticado();
		RedSocialAdministrador redSocial = repository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró la red social solicitada."));
		repository.delete(redSocial);
	}

	private void validarEnlace(String enlace) {
		String valor = enlace == null ? "" : enlace.trim();
		if (!valor.matches("(?i)^https?://.+")) {
			throw new BusinessRuleException("El enlace debe comenzar con http:// o https://.");
		}
	}

	private Usuario administradorAutenticado() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null) {
			throw new AccessDeniedException("Se requiere un usuario autenticado.");
		}
		Usuario usuario = usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new AccessDeniedException("No se encontró el usuario autenticado."));
		if (usuario.getRol() != Rol.ADMIN) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}
		return usuario;
	}

	private RedSocialResponse aResponse(RedSocialAdministrador redSocial) {
		return new RedSocialResponse(redSocial.getId(), redSocial.getNombre(), redSocial.getEnlace(),
				redSocial.isActiva(), redSocial.getFechaCreacion(), redSocial.getFechaActualizacion());
	}
}

