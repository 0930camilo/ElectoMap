package com.campania.service.impl;

import com.campania.dto.frase.FraseLiderRequest;
import com.campania.dto.frase.FraseLiderResponse;
import com.campania.entity.FraseLider;
import com.campania.entity.Usuario;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.FraseLiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.service.FraseLiderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
@Transactional
public class FraseLiderServiceImpl implements FraseLiderService {
	private final FraseLiderRepository repository;
	private final UsuarioRepository usuarioRepository;

	@Override
	@Transactional(readOnly = true)
	public Page<FraseLiderResponse> listar(Pageable pageable) {
		Usuario administrador = administradorAutenticado();
		return repository.findAllByAdministrador_Id(administrador.getId(), pageable).map(this::aResponse);
	}

	@Override
	@Transactional(readOnly = true)
	public FraseLiderResponse buscarPorId(Long id) {
		Usuario administrador = administradorAutenticado();
		FraseLider frase = repository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró la frase solicitada."));
		return aResponse(frase);
	}

	@Override
	public FraseLiderResponse crear(FraseLiderRequest request) {
		Usuario administrador = administradorAutenticado();
		String texto = request.texto().trim();
		if (repository.existsByAdministrador_IdAndTextoIgnoreCase(administrador.getId(), texto)) {
			throw new BusinessRuleException("Ya tienes registrada una frase con ese texto.");
		}
		FraseLider frase = new FraseLider();
		frase.setAdministrador(administrador);
		aplicar(frase, texto, request);
		return aResponse(repository.save(frase));
	}

	@Override
	public FraseLiderResponse actualizar(Long id, FraseLiderRequest request) {
		Usuario administrador = administradorAutenticado();
		FraseLider frase = repository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró la frase solicitada."));
		String texto = request.texto().trim();
		if (!frase.getTexto().equalsIgnoreCase(texto)
				&& repository.existsByAdministrador_IdAndTextoIgnoreCase(administrador.getId(), texto)) {
			throw new BusinessRuleException("Ya tienes registrada una frase con ese texto.");
		}
		aplicar(frase, texto, request);
		return aResponse(repository.save(frase));
	}

	@Override
	public void eliminar(Long id) {
		Usuario administrador = administradorAutenticado();
		FraseLider frase = repository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró la frase solicitada."));
		repository.delete(frase);
	}

	@Override
	@Transactional(readOnly = true)
	public String obtenerFraseAleatoria(Long administradorId) {
		var predeterminada = repository.findFirstByAdministrador_IdAndPredeterminadaTrueAndActivaTrue(administradorId);
		if (predeterminada.isPresent()) return predeterminada.get().getTexto();
		List<FraseLider> activas = repository.findByAdministrador_IdAndActivaTrueOrderByIdAsc(administradorId);
		if (activas.isEmpty()) return null;
		return activas.get(ThreadLocalRandom.current().nextInt(activas.size())).getTexto();
	}

	@Override
	@Transactional(readOnly = true)
	public String obtenerFrasePorId(Long id) {
		FraseLider frase = repository.findById(id).orElseThrow(() ->
				new ResourceNotFoundException("No se encontró la frase seleccionada."));
		if (!frase.isActiva()) {
			throw new BusinessRuleException("La frase seleccionada está inactiva.");
		}
		return frase.getTexto();
	}

	private void aplicar(FraseLider frase, String texto, FraseLiderRequest request) {
		frase.setTexto(texto);
		frase.setActiva(request.activa());
		frase.setPredeterminada(request.predeterminada());
		if (request.predeterminada() && !request.activa()) {
			throw new BusinessRuleException("Una frase predeterminada debe estar activa.");
		}
		if (request.predeterminada()) {
			repository.findAllByAdministrador_Id(frase.getAdministrador().getId()).forEach(otra -> {
				if (otra != frase && otra.isPredeterminada()) {
					otra.setPredeterminada(false);
				}
			});
		}
	}

	private FraseLiderResponse aResponse(FraseLider frase) {
		return new FraseLiderResponse(frase.getId(), frase.getTexto(), frase.isActiva(),
				frase.isPredeterminada(), frase.getFechaCreacion(), frase.getFechaActualizacion());
	}

	private Usuario administradorAutenticado() {
		String username = SecurityContextHolder.getContext().getAuthentication().getName();
		Usuario usuario = usuarioRepository.findByUsername(username)
				.orElseThrow(() -> new AccessDeniedException("No se encontró el usuario administrador."));
		if (usuario.getRol() != com.campania.entity.Rol.ADMIN) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}
		return usuario;
	}
}
