package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.sms.CodigoSmsRequest;
import com.campania.dto.sms.CodigoVinculacionSmsResponse;
import com.campania.dto.sms.NumeroSalidaSmsRequest;
import com.campania.dto.sms.ValidarCodigoSmsResponse;
import com.campania.service.CodigoVinculacionSmsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sms/vinculacion")
@RequiredArgsConstructor
public class CodigoVinculacionSmsController {
	private final CodigoVinculacionSmsService service;

	@PostMapping("/codigo")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<ApiResponse<CodigoVinculacionSmsResponse>> generarCodigo() {
		return ResponseEntity.ok(ApiResponse.success("Código SMS generado.", service.generarCodigo()));
	}

	@PutMapping("/numero-salida")
	@PreAuthorize("hasRole('ADMIN')")
	public ResponseEntity<ApiResponse<CodigoVinculacionSmsResponse>> configurarNumero(
			@Valid @RequestBody NumeroSalidaSmsRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Número de salida configurado.",
				service.configurarNumeroSalida(request.numeroSalida())));
	}

	@PostMapping("/validar")
	public ResponseEntity<ApiResponse<ValidarCodigoSmsResponse>> validar(@Valid @RequestBody CodigoSmsRequest request) {
		return ResponseEntity.ok(ApiResponse.success("Código válido.", service.validarCodigo(request.codigo())));
	}

}
