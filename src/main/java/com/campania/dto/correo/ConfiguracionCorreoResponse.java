package com.campania.dto.correo;

public record ConfiguracionCorreoResponse(
		boolean configurado,
		String correoOrigen,
		String smtpHost,
		int smtpPuerto,
		String smtpUsuario,
		boolean startTls,
		boolean ssl
) {
}
