package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.sms.SmsEnviarRequest;
import com.campania.dto.sms.SmsPruebaRequest;
import com.campania.service.SmsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sms")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SmsController {

	private final SmsService smsService;

	@PostMapping("/prueba")
	public ResponseEntity<ApiResponse<Void>> enviarPrueba(
			@Valid @RequestBody SmsPruebaRequest request
	) {
		smsService.enviarSmsPrueba(request.telefono());
		return ResponseEntity.ok(ApiResponse.success("SMS de prueba enviado correctamente.", null));
	}

	@PostMapping("/enviar")
	public ResponseEntity<ApiResponse<Void>> enviarMensaje(
			@Valid @RequestBody SmsEnviarRequest request
	) {
		smsService.enviarPlantillaTrial(request.telefono());
		return ResponseEntity.ok(ApiResponse.success("SMS de plantilla enviado correctamente.", null));
	}
}
