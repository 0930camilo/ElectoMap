package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.PageResponse;
import com.campania.dto.redsocial.RedSocialRequest;
import com.campania.dto.redsocial.RedSocialResponse;
import com.campania.service.RedSocialAdministradorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/redes-sociales")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class RedSocialAdministradorController {
	private final RedSocialAdministradorService redSocialService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<RedSocialResponse>>> listar(Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.success("Redes sociales consultadas correctamente.",
				PageResponse.from(redSocialService.listar(pageable))));
	}

	@GetMapping("/activas")
	public ResponseEntity<ApiResponse<List<RedSocialResponse>>> listarActivas() {
		return ResponseEntity.ok(ApiResponse.success("Redes sociales activas consultadas correctamente.",
				redSocialService.listarActivas()));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<RedSocialResponse>> buscarPorId(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.success("Red social consultada correctamente.",
				redSocialService.buscarPorId(id)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<RedSocialResponse>> crear(@Valid @RequestBody RedSocialRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Red social creada correctamente.",
				redSocialService.crear(request)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<RedSocialResponse>> actualizar(
			@PathVariable Long id,
			@Valid @RequestBody RedSocialRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Red social actualizada correctamente.",
				redSocialService.actualizar(id, request)));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Long id) {
		redSocialService.eliminar(id);
		return ResponseEntity.ok(ApiResponse.success("Red social eliminada correctamente.", null));
	}
}

