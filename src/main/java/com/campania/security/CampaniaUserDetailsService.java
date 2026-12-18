package com.campania.security;

import com.campania.repository.UsuarioRepository;
import com.campania.entity.EstadoUsuario;
import com.campania.entity.EstadoLider;
import com.campania.entity.Rol;
import com.campania.repository.LiderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CampaniaUserDetailsService implements UserDetailsService {

	private final UsuarioRepository usuarioRepository;
	private final LiderRepository liderRepository;

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
		return usuarioRepository.findByUsername(username)
				.map(usuario -> {
					if (usuario.getEstado() == EstadoUsuario.INACTIVO) {
						String message = usuario.getRol() == Rol.ADMIN
								? "La cuenta de administrador está inactiva."
								: "La cuenta de usuario está inactiva.";
						throw new DisabledException(message);
					}
					if (usuario.getRol() == Rol.LIDER) {
						liderRepository.findByUsuario_Id(usuario.getId()).ifPresent(lider -> {
							if (lider.getEstado() != EstadoLider.ACTIVO) {
								throw new DisabledException("La cuenta de líder está inactiva.");
							}
							boolean administradorInactivo = usuarioRepository.findById(lider.getAdministradorId())
									.map(administrador -> administrador.getEstado() != EstadoUsuario.ACTIVO)
									.orElse(true);
							if (administradorInactivo) {
								throw new DisabledException(
										"El administrador asociado a este líder está inactivo.");
							}
						});
					}
					return UsuarioPrincipal.from(usuario);
				})
				.orElseThrow(() -> new UsernameNotFoundException("Usuario o contraseña incorrectos."));
	}
}
