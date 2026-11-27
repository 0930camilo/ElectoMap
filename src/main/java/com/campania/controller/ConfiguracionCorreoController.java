package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.correo.ConfiguracionCorreoRequest;
import com.campania.dto.correo.ConfiguracionCorreoResponse;
import com.campania.service.ConfiguracionCorreoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/correo/configuracion")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ConfiguracionCorreoController {

	private final ConfiguracionCorreoService configuracionCorreoService;

	@GetMapping
	public ResponseEntity<ApiResponse<ConfiguracionCorreoResponse>> consultar() {
		return ResponseEntity.ok(ApiResponse.success("Configuración de correo consultada.",
				configuracionCorreoService.consultar()));
	}

	@PutMapping
	public ResponseEntity<ApiResponse<ConfiguracionCorreoResponse>> guardar(
			@Valid @RequestBody ConfiguracionCorreoRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Configuración de correo guardada.",
				configuracionCorreoService.guardar(request)));
	}

	@PutMapping("/clave-aplicacion")
	public ResponseEntity<ApiResponse<ConfiguracionCorreoResponse>> actualizarClaveAplicacion(
			@Valid @RequestBody ConfiguracionCorreoRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Clave de aplicación actualizada.",
				configuracionCorreoService.actualizarClaveAplicacion(request)));
	}
}
