package com.campania.ai.service;

import com.campania.entity.Lider;
import com.campania.entity.Rol;
import com.campania.repository.LiderRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AiDataService {

	private final VotanteRepository votanteRepository;
	private final LiderRepository liderRepository;
	private final UsuarioRepository usuarioRepository;

	public AiDataService(VotanteRepository votanteRepository, LiderRepository liderRepository,
						 UsuarioRepository usuarioRepository) {
		this.votanteRepository = votanteRepository;
		this.liderRepository = liderRepository;
		this.usuarioRepository = usuarioRepository;
	}

	public VotanteRepository.MunicipioStats consultarMunicipio(String municipio) {
		String nombre = validarMunicipio(municipio);
		var usuario = usuarioActual();
		List<VotanteRepository.MunicipioStats> rows;
		if (usuario.getRol() == Rol.ADMIN) {
			rows = votanteRepository.estadisticasMunicipioDeAdministrador(nombre, usuario.getUsername());
		} else if (usuario.getRol() == Rol.LIDER) {
			Lider lider = liderRepository.findByUsuario_Id(usuario.getId())
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
							"El perfil de líder no está disponible."));
			rows = votanteRepository.estadisticasMunicipioDeLider(nombre, lider.getId());
		} else {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Rol no autorizado.");
		}
		return rows.stream().findFirst().orElse(null);
	}

	public List<String> consultarPuestos(String municipio) {
		String nombre = validarMunicipio(municipio);
		var usuario = usuarioActual();
		if (usuario.getRol() == Rol.ADMIN) {
			return votanteRepository.puestosMunicipioDeAdministrador(nombre, usuario.getUsername());
		}
		if (usuario.getRol() == Rol.LIDER) {
			Lider lider = liderRepository.findByUsuario_Id(usuario.getId())
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
							"El perfil de líder no está disponible."));
			return votanteRepository.puestosMunicipioDeLider(nombre, lider.getId());
		}
		throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Rol no autorizado.");
	}

	public String validarMunicipio(String municipio) {
		if (municipio == null || municipio.isBlank() || municipio.length() > 100) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El municipio debe tener entre 1 y 100 caracteres.");
		}
		return municipio.trim();
	}

	private com.campania.entity.Usuario usuarioActual() {
		var authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !authentication.isAuthenticated()
				|| "anonymousUser".equals(authentication.getPrincipal())) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Se requiere una sesión autenticada.");
		}
		return usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
						"La cuenta autenticada ya no está disponible."));
	}
}
