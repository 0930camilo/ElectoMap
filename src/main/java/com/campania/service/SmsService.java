package com.campania.service;

public interface SmsService {

	void enviarAgradecimiento(String telefono, String nombreOrganizacion);

	void enviarAgradecimiento(String telefono, String nombreOrganizacion, String frase);

	void enviarAgradecimiento(String telefono, String nombreOrganizacion, String frase, String redesSociales);

	void enviarSmsPrueba(String telefono);

	void enviarMensaje(String telefono, String mensaje);

	void enviarMensajePrueba(String telefono);

	void enviarMensaje(Long administradorId, String telefono, String mensaje);

	void enviarAgradecimiento(Long administradorId, String telefono, String nombreOrganizacion,
			String frase, String redesSociales);
}