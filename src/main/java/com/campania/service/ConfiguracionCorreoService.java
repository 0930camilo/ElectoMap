package com.campania.service;

import com.campania.dto.correo.ConfiguracionCorreoRequest;
import com.campania.dto.correo.ConfiguracionCorreoResponse;

public interface ConfiguracionCorreoService {

	ConfiguracionCorreoResponse consultar();

	ConfiguracionCorreoResponse guardar(ConfiguracionCorreoRequest request);

	ConfiguracionCorreoResponse actualizarClaveAplicacion(ConfiguracionCorreoRequest request);
}
