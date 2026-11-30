package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.PageResponse;
import com.campania.dto.evento.EventoEnvioRequest;
import com.campania.dto.evento.EventoEnvioResponse;
import com.campania.dto.evento.EventoRequest;
import com.campania.dto.evento.EventoResponse;
import com.campania.dto.evento.EventoVotantesEnvioResponse;
import com.campania.service.EventoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/eventos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class EventoController {

	private final EventoService eventoService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<EventoResponse>>> listar(Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.success("Eventos consultados correctamente.",
				PageResponse.from(eventoService.listar(pageable))));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<EventoResponse>> buscarPorId(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.success("Evento consultado correctamente.",
				eventoService.buscarPorId(id)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<EventoResponse>> crear(@Valid @RequestBody EventoRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Evento creado correctamente.", eventoService.crear(request)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<EventoResponse>> actualizar(
			@PathVariable Long id,
			@Valid @RequestBody EventoRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Evento actualizado correctamente.",
				eventoService.actualizar(id, request)));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Long id) {
		eventoService.eliminar(id);
		return ResponseEntity.ok(ApiResponse.success("Evento eliminado correctamente.", null));
	}

	@PostMapping("/{id}/enviar")
	public ResponseEntity<ApiResponse<EventoEnvioResponse>> enviarALideres(
			@PathVariable Long id,
			@Valid @RequestBody EventoEnvioRequest request
	) {
		EventoEnvioResponse resultado = eventoService.enviarALideres(id, request.liderIds());
		String mensaje = "Resultado del envío de invitaciones del evento.";
		return ResponseEntity.ok(ApiResponse.success(mensaje, resultado));
	}

	@PostMapping("/{id}/enviar-sms")
	public ResponseEntity<ApiResponse<EventoEnvioResponse>> enviarPorSmsALideres(
			@PathVariable Long id,
			@Valid @RequestBody EventoEnvioRequest request
	) {
		EventoEnvioResponse resultado = eventoService.enviarPorSmsALideres(id, request.liderIds());
		return ResponseEntity.ok(ApiResponse.success(
				"Resultado de solicitudes SMS aceptadas por el gateway; no confirma entrega al teléfono.",
				resultado));
	}

	@PostMapping("/{id}/enviar-sms-votantes")
	public ResponseEntity<ApiResponse<EventoVotantesEnvioResponse>> enviarPorSmsAVotantesDeLideres(
			@PathVariable Long id,
			@Valid @RequestBody EventoEnvioRequest request
	) {
		EventoVotantesEnvioResponse resultado =
				eventoService.enviarPorSmsAVotantesDeLideres(id, request.liderIds());
		return ResponseEntity.ok(ApiResponse.success(
				"Resultado de solicitudes SMS a votantes aceptadas por el gateway; "
						+ "no confirma entrega al teléfono.",
				resultado));
	}
}
