package com.campania.service.impl;

import com.campania.dto.correo.ConfiguracionCorreoRequest;
import com.campania.dto.correo.ConfiguracionCorreoResponse;
import com.campania.entity.ConfiguracionCorreoAdministrador;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.exception.BusinessRuleException;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.ConfiguracionCorreoAdministradorRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.service.ConfiguracionCorreoService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ConfiguracionCorreoServiceImpl implements ConfiguracionCorreoService {

	private static final String SMTP_HOST_GMAIL = "smtp.gmail.com";
	private static final int SMTP_PUERTO_GMAIL = 587;

	private final ConfiguracionCorreoAdministradorRepository configuracionRepository;
	private final UsuarioRepository usuarioRepository;

	@Override
	@Transactional(readOnly = true)
	public ConfiguracionCorreoResponse consultar() {
		Usuario administrador = administradorAutenticado();
		if (administrador.getEmail() == null || administrador.getEmail().isBlank()) {
			return new ConfiguracionCorreoResponse(false, null, null, 0, null, false, false);
		}
		return configuracionRepository.findByAdministrador_Id(administrador.getId())
				.map(this::aResponse)
				.orElseGet(() -> new ConfiguracionCorreoResponse(false, administrador.getEmail(),
						SMTP_HOST_GMAIL, SMTP_PUERTO_GMAIL, administrador.getEmail(), true, false));
	}

	@Override
	public ConfiguracionCorreoResponse guardar(ConfiguracionCorreoRequest request) {
		Usuario administrador = administradorAutenticado();
		if (administrador.getEmail() == null || administrador.getEmail().isBlank()) {
			throw new BusinessRuleException(
					"Registra primero el correo del aspirante en su perfil para configurar el envío.");
		}

		ConfiguracionCorreoAdministrador configuracion = configuracionRepository
				.findByAdministrador_Id(administrador.getId())
				.orElseGet(ConfiguracionCorreoAdministrador::new);
		String correo = administrador.getEmail().trim();
		String claveAplicacion = request.claveAplicacion().replaceAll("\\s", "");
		if (claveAplicacion.isEmpty()) {
			throw new BusinessRuleException("La clave de aplicación SMTP es obligatoria.");
		}
		configuracion.setAdministrador(administrador);
		configuracion.setCorreoOrigen(correo);
		configuracion.setSmtpHost(SMTP_HOST_GMAIL);
		configuracion.setSmtpPuerto(SMTP_PUERTO_GMAIL);
		configuracion.setSmtpUsuario(correo);
		configuracion.setClaveAplicacion(claveAplicacion);
		configuracion.setStartTls(true);
		configuracion.setSsl(false);
		return aResponse(configuracionRepository.save(configuracion));
	}

	@Override
	public ConfiguracionCorreoResponse actualizarClaveAplicacion(ConfiguracionCorreoRequest request) {
		Usuario administrador = administradorAutenticado();
		ConfiguracionCorreoAdministrador configuracion = configuracionRepository
				.findByAdministrador_Id(administrador.getId())
				.orElseThrow(() -> new ResourceNotFoundException(
						"No hay una configuración de correo guardada para actualizar."));
		configuracion.setClaveAplicacion(normalizarClaveAplicacion(request.claveAplicacion()));
		return aResponse(configuracionRepository.save(configuracion));
	}

	private String normalizarClaveAplicacion(String claveAplicacion) {
		String claveNormalizada = claveAplicacion.replaceAll("\\s", "");
		if (claveNormalizada.isEmpty()) {
			throw new BusinessRuleException("La clave de aplicación SMTP es obligatoria.");
		}
		return claveNormalizada;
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

	private ConfiguracionCorreoResponse aResponse(ConfiguracionCorreoAdministrador configuracion) {
		return new ConfiguracionCorreoResponse(true, configuracion.getAdministrador().getEmail(),
				configuracion.getSmtpHost(), configuracion.getSmtpPuerto(),
				configuracion.getSmtpUsuario(), configuracion.isStartTls(), configuracion.isSsl());
	}
}
