package com.campania.service.impl;

import com.campania.dto.evento.EventoRequest;
import com.campania.dto.evento.EventoEnvioResponse;
import com.campania.dto.evento.EventoResponse;
import com.campania.dto.evento.EventoVotantesEnvioResponse;
import com.campania.entity.AccionAuditoria;
import com.campania.entity.EstadoLider;
import com.campania.entity.Evento;
import com.campania.entity.FraseLider;
import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.EventoEmailException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.EventoRepository;
import com.campania.repository.FraseLiderRepository;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import com.campania.repository.RedSocialAdministradorRepository;
import com.campania.service.AuditoriaService;
import com.campania.service.EventoEmailService;
import com.campania.service.EventoService;
import com.campania.service.SmsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EventoServiceImpl implements EventoService {

	private final EventoRepository eventoRepository;
	private final LiderRepository liderRepository;
	private final UsuarioRepository usuarioRepository;
	private final VotanteRepository votanteRepository;
	private final FraseLiderRepository fraseLiderRepository;
	private final AuditoriaService auditoriaService;
	private final EventoEmailService eventoEmailService;
	private final SmsService smsService;
	private final RedSocialAdministradorRepository redSocialAdministradorRepository;

	@Override
	@Transactional(readOnly = true)
	public Page<EventoResponse> listar(Pageable pageable) {
		Usuario administrador = administradorAutenticado();
		return eventoRepository.findAllByAdministrador_Id(administrador.getId(), pageable)
				.map(this::aResponse);
	}

	@Override
	@Transactional(readOnly = true)
	public EventoResponse buscarPorId(Long id) {
		Usuario administrador = administradorAutenticado();
		Evento evento = eventoRepository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el evento solicitado."));
		return aResponse(evento);
	}

	@Override
	public EventoResponse crear(EventoRequest request) {
		Usuario administrador = administradorAutenticado();
		Evento evento = new Evento();
		aplicarCambios(evento, request);
		evento.setAdministrador(administrador);

		Evento guardado = eventoRepository.save(evento);
		auditoriaService.registrar(AccionAuditoria.CREAR, "EVENTO", guardado.getId(),
				"Se creó el evento " + guardado.getTitulo() + ".");
		return aResponse(guardado);
	}

	@Override
	public EventoResponse actualizar(Long id, EventoRequest request) {
		Usuario administrador = administradorAutenticado();
		Evento evento = eventoRepository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el evento solicitado."));
		aplicarCambios(evento, request);
		Evento actualizado = eventoRepository.save(evento);
		auditoriaService.registrar(AccionAuditoria.ACTUALIZAR, "EVENTO", actualizado.getId(),
				"Se actualizó el evento " + actualizado.getTitulo() + ".");
		return aResponse(actualizado);
	}

	@Override
	public void eliminar(Long id) {
		Usuario administrador = administradorAutenticado();
		Evento evento = eventoRepository.findByIdAndAdministrador_Id(id, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el evento solicitado."));
		auditoriaService.registrar(AccionAuditoria.ELIMINAR, "EVENTO", evento.getId(),
				"Se eliminó el evento " + evento.getTitulo() + ".");
		eventoRepository.delete(evento);
	}

	@Override
	public EventoEnvioResponse enviarALideres(Long eventoId, List<Long> liderIds) {
		Usuario administrador = administradorAutenticado();
		Evento evento = eventoRepository.findByIdAndAdministrador_Id(eventoId, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el evento solicitado."));

		List<Lider> seleccionados = seleccionarLideres(administrador, liderIds);
		if (seleccionados.stream().anyMatch(lider -> lider.getEmail() == null || lider.getEmail().isBlank())) {
			throw new BusinessRuleException(
					"Todos los líderes seleccionados deben tener un correo registrado.");
		}

		List<Long> fallidos = new java.util.ArrayList<>();
		for (Lider lider : seleccionados) {
			try {
				eventoEmailService.enviarInvitacion(lider, evento);
			} catch (EventoEmailException exception) {
				log.warn("Falló el envío de invitación evento={} lider={} tipoError={}",
						eventoId, lider.getId(), exception.getCause().getClass().getSimpleName());
				fallidos.add(lider.getId());
			}
		}

		return new EventoEnvioResponse(eventoId, seleccionados.size(),
				seleccionados.size() - fallidos.size(), List.copyOf(fallidos));
	}

	@Override
	public EventoEnvioResponse enviarPorSmsALideres(Long eventoId, List<Long> liderIds) {
		Usuario administrador = administradorAutenticado();
		Evento evento = eventoRepository.findByIdAndAdministrador_Id(eventoId, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el evento solicitado."));
		List<Lider> seleccionados = seleccionarLideres(administrador, liderIds);
		List<Long> fallidos = new java.util.ArrayList<>();

		for (Lider lider : seleccionados) {
			String telefono = normalizarTelefono(lider.getTelefono());
			if (telefono == null || !telefono.matches("\\+[1-9]\\d{7,14}")) {
				log.warn("No se envió SMS de evento={} al lider={}: teléfono faltante o inválido.",
						eventoId, lider.getId());
				fallidos.add(lider.getId());
				continue;
			}
			try {
				smsService.enviarMensaje(administrador.getId(), telefono,
						construirMensajeSms(lider.getNombres(), lider.getApellidos(), evento));
				log.info("El gateway aceptó el SMS de evento={} para lider={}", eventoId, lider.getId());
			} catch (RuntimeException exception) {
				log.warn("Falló el envío SMS de evento={} lider={} tipoError={}",
						eventoId, lider.getId(), exception.getClass().getSimpleName());
				fallidos.add(lider.getId());
			}
		}

		return new EventoEnvioResponse(eventoId, seleccionados.size(),
				seleccionados.size() - fallidos.size(), List.copyOf(fallidos));
	}

	@Override
	public EventoVotantesEnvioResponse enviarPorSmsAVotantesDeLideres(Long eventoId, List<Long> liderIds) {
		Usuario administrador = administradorAutenticado();
		Evento evento = eventoRepository.findByIdAndAdministrador_Id(eventoId, administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el evento solicitado."));
		List<Lider> seleccionados = seleccionarLideres(administrador, liderIds);
		List<Long> idsLideres = seleccionados.stream().map(Lider::getId).toList();
		List<Votante> votantes = votanteRepository.buscarVigentesDeLideres(idsLideres, administrador.getId());
		List<Long> fallidos = new java.util.ArrayList<>();
		int omitidosSinConsentimiento = 0;
		int omitidosSinTelefono = 0;
		int solicitados = 0;
		int enviados = 0;

		for (Votante votante : votantes) {
			if (!votante.isAceptaSms()) {
				omitidosSinConsentimiento++;
				continue;
			}
			String telefono = normalizarTelefono(votante.getTelefono());
			if (telefono == null || !telefono.matches("\\+[1-9]\\d{7,14}")) {
				omitidosSinTelefono++;
				continue;
			}
			solicitados++;
			try {
				smsService.enviarMensaje(administrador.getId(), telefono,
						construirMensajeSms(votante.getNombres(), votante.getApellidos(), evento));
				enviados++;
				log.info("El gateway aceptó el SMS de evento={} para votante={}", eventoId, votante.getId());
			} catch (RuntimeException exception) {
				log.warn("Falló el envío SMS de evento={} votante={} tipoError={}",
						eventoId, votante.getId(), exception.getClass().getSimpleName());
				fallidos.add(votante.getId());
			}
		}

		return new EventoVotantesEnvioResponse(eventoId, seleccionados.size(), votantes.size(),
				omitidosSinConsentimiento, omitidosSinTelefono, solicitados, enviados, List.copyOf(fallidos));
	}

	private List<Lider> seleccionarLideres(Usuario administrador, List<Long> liderIds) {
		Set<Long> idsUnicos = new HashSet<>(liderIds);
		if (idsUnicos.size() != liderIds.size()) {
			throw new BusinessRuleException("No repitas identificadores de líderes.");
		}

		List<Lider> seleccionados = liderRepository
				.findAllByCabecera_Usuario_Username(administrador.getUsername()).stream()
				.filter(lider -> idsUnicos.contains(lider.getId()))
				.toList();
		if (seleccionados.size() != idsUnicos.size()) {
			throw new ResourceNotFoundException(
					"Uno o más líderes seleccionados no pertenecen a tu organización.");
		}
		if (seleccionados.stream().anyMatch(lider -> lider.getEstado() != EstadoLider.ACTIVO)) {
			throw new BusinessRuleException("Solo puedes enviar eventos a líderes activos.");
		}
		return seleccionados;
	}

	private String construirMensajeSms(String nombres, String apellidos, Evento evento) {
		Usuario remitente = evento.getAdministrador();
		StringBuilder mensaje = new StringBuilder("Hola ")
				.append(nombres).append(" ").append(apellidos)
				.append(", te invitamos al evento. Fecha: ")
				.append(evento.getFechaHora().format(
						java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")))
				.append(". Lugar: ").append(evento.getLugar());
		if (evento.getDescripcion() != null && !evento.getDescripcion().isBlank()) {
			mensaje.append(". ").append(evento.getDescripcion());
		}
		mensaje.append(". Att. ").append(remitente.getNombres())
				.append(" ").append(remitente.getApellidos());
		if (evento.getFraseLider() != null) {
			mensaje.append("\n\n").append(evento.getFraseLider().getTexto());
		}

		// Agregar redes sociales activas
		List<com.campania.entity.RedSocialAdministrador> redes = redSocialAdministradorRepository
				.findAllByAdministrador_IdAndActivaTrueOrderByIdAsc(evento.getAdministrador().getId());
		if (!redes.isEmpty()) {
			mensaje.append("\n\nSíguenos:");
			for (com.campania.entity.RedSocialAdministrador red : redes) {
				mensaje.append("\n").append(red.getNombre()).append(": ").append(red.getEnlace());
			}
		}

		return mensaje.toString();
	}

	private String normalizarTelefono(String telefono) {
		if (telefono == null || telefono.isBlank()) {
			return null;
		}
		String compacto = telefono.trim().replaceAll("[\\s().-]", "");
		String digitos = compacto.replaceAll("\\D", "");
		if (digitos.matches("3\\d{9}")) {
			return "+57" + digitos;
		}
		if (digitos.matches("57\\d{10}")) {
			return "+" + digitos;
		}
		return compacto.startsWith("+") ? compacto : "+" + compacto;
	}

	private void aplicarCambios(Evento evento, EventoRequest request) {
		evento.setTitulo(request.titulo().trim());
		evento.setTipo(request.tipo().trim());
		evento.setDescripcion(request.descripcion());
		evento.setFechaHora(request.fechaHora());
		evento.setLugar(request.lugar().trim());

		Usuario administrador = administradorAutenticado();
		FraseLider frase;
		if (request.fraseLiderId() != null) {
			frase = fraseLiderRepository.findByIdAndAdministrador_Id(request.fraseLiderId(), administrador.getId())
					.orElseThrow(() -> new ResourceNotFoundException("No se encontró la frase seleccionada para tu organización."));
			if (!frase.isActiva()) throw new BusinessRuleException("La frase seleccionada está inactiva.");
		} else {
			frase = fraseLiderRepository.findFirstByAdministrador_IdAndPredeterminadaTrueAndActivaTrue(administrador.getId()).orElse(null);
			if (frase == null) {
				List<FraseLider> activas = fraseLiderRepository.findByAdministrador_IdAndActivaTrueOrderByIdAsc(administrador.getId());
				if (!activas.isEmpty()) frase = activas.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(activas.size()));
			}
		}
		evento.setFraseLider(frase);
	}

	private Usuario administradorAutenticado() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}
		Usuario usuario = usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el administrador autenticado."));
		if (usuario.getRol() != Rol.ADMIN) {
			throw new BusinessRuleException("El usuario autenticado no tiene rol de administrador.");
		}
		return usuario;
	}

	private EventoResponse aResponse(Evento evento) {
		return new EventoResponse(
				evento.getId(),
				evento.getTitulo(),
				evento.getTipo(),
				evento.getDescripcion(),
				evento.getFechaHora(),
				evento.getLugar(),
				evento.getAdministrador().getId(),
				evento.getAdministrador().getUsername(),
				evento.getFechaCreacion(),
				evento.getFechaActualizacion(),
				evento.getFraseLider() != null ? evento.getFraseLider().getId() : null,
				evento.getFraseLider() != null ? evento.getFraseLider().getTexto() : null);
	}
}
