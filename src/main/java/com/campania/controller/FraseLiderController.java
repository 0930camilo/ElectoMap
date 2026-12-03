package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.PageResponse;
import com.campania.dto.frase.FraseLiderRequest;
import com.campania.dto.frase.FraseLiderResponse;
import com.campania.service.FraseLiderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/frases")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class FraseLiderController {
	private final FraseLiderService fraseLiderService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<FraseLiderResponse>>> listar(Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.success("Frases consultadas correctamente.",
				PageResponse.from(fraseLiderService.listar(pageable))));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<FraseLiderResponse>> buscar(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.success("Frase consultada correctamente.",
				fraseLiderService.buscarPorId(id)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<FraseLiderResponse>> crear(@Valid @RequestBody FraseLiderRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Frase creada correctamente.",
				fraseLiderService.crear(request)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<FraseLiderResponse>> actualizar(@PathVariable Long id,
			@Valid @RequestBody FraseLiderRequest request) {
		return ResponseEntity.ok(ApiResponse.success("Frase actualizada correctamente.",
				fraseLiderService.actualizar(id, request)));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<ApiResponse<Void>> eliminar(@PathVariable Long id) {
		fraseLiderService.eliminar(id);
		return ResponseEntity.ok(ApiResponse.success("Frase eliminada correctamente.", null));
	}
}

