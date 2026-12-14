package com.campania.service;

public record LiderRegistradoEvent(
		String telefono,
		String nombre,
		String nombreOrganizacion,
		String username,
		String password,
		Long administradorId
) {
	@Override
	public String toString() {
		return "LiderRegistradoEvent[telefono=%s, nombre=%s, username=%s, password=[REDACTED], administradorId=%s]"
				.formatted(telefono, nombre, username, administradorId);
	}
}
