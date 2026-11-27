package com.campania.controller;

import com.campania.dto.ApiResponse;
import com.campania.dto.PageResponse;
import com.campania.dto.cabecera.CabeceraEstadoRequest;
import com.campania.dto.cabecera.CabeceraDatasetMapaResponse;
import com.campania.dto.cabecera.AnalisisCoberturaCabecerasResponse;
import com.campania.dto.cabecera.AvancePartidoDatasetResponse;
import com.campania.dto.cabecera.CabeceraRequest;
import com.campania.dto.cabecera.CabeceraResponse;
import com.campania.dto.cabecera.ResumenGeneralDatasetMapaResponse;
import com.campania.service.CabeceraService;
import com.campania.service.DatasetCabeceraMapaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cabeceras")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class CabeceraController {

	private final CabeceraService cabeceraService;
	private final DatasetCabeceraMapaService datasetCabeceraMapaService;

	@GetMapping("/dataset/mapa")
	public ResponseEntity<ApiResponse<List<CabeceraDatasetMapaResponse>>> listarDatasetParaMapa() {
		return ResponseEntity.ok(ApiResponse.success(
				"Cabeceras y resultados históricos del dataset consultados correctamente.",
				datasetCabeceraMapaService.listarCabeceras()));
	}

	@GetMapping("/dataset/mapa/resumen")
	public ResponseEntity<ApiResponse<ResumenGeneralDatasetMapaResponse>> obtenerResumenDatasetParaMapa() {
		return ResponseEntity.ok(ApiResponse.success(
				"Resumen general de resultados históricos consultado correctamente.",
				datasetCabeceraMapaService.obtenerResumenGeneral()));
	}

	@GetMapping("/dataset/mapa/analisis-organizacion")
	public ResponseEntity<ApiResponse<AnalisisCoberturaCabecerasResponse>> obtenerAnalisisCoberturaOrganizacion() {
		return ResponseEntity.ok(ApiResponse.success(
				"Análisis agregado de cabeceras y cobertura de la organización consultado correctamente.",
				datasetCabeceraMapaService.obtenerAnalisisCoberturaAdministrador()));
	}

	@GetMapping("/dataset/mapa/avance-partido")
	public ResponseEntity<ApiResponse<AvancePartidoDatasetResponse>> obtenerAvancePorPartido(
			@RequestParam String partido
	) {
		return ResponseEntity.ok(ApiResponse.success(
				"Comparación agregada con el resultado histórico del partido consultado correctamente.",
				datasetCabeceraMapaService.obtenerAvancePartidoAdministrador(partido)));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CabeceraResponse>>> listar(
			@RequestParam(required = false) String nombre,
			Pageable pageable
	) {
		return ResponseEntity.ok(ApiResponse.success("Cabeceras consultadas correctamente.",
				PageResponse.from(cabeceraService.listar(nombre, pageable))));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ApiResponse<CabeceraResponse>> buscarPorId(@PathVariable Long id) {
		return ResponseEntity.ok(ApiResponse.success("Cabecera consultada correctamente.",
				cabeceraService.buscarPorId(id)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<CabeceraResponse>> crear(@Valid @RequestBody CabeceraRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Cabecera creada correctamente.", cabeceraService.crear(request)));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ApiResponse<CabeceraResponse>> actualizar(
			@PathVariable Long id,
			@Valid @RequestBody CabeceraRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Cabecera actualizada correctamente.",
				cabeceraService.actualizar(id, request)));
	}

	@PatchMapping("/{id}/estado")
	public ResponseEntity<ApiResponse<CabeceraResponse>> cambiarEstado(
			@PathVariable Long id,
			@Valid @RequestBody CabeceraEstadoRequest request
	) {
		return ResponseEntity.ok(ApiResponse.success("Estado de cabecera actualizado correctamente.",
				cabeceraService.cambiarEstado(id, request.estado())));
	}
}
