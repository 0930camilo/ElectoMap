package com.campania.ai.controller;

import com.campania.ai.dto.ChartData;
import com.campania.ai.dto.CompareChartRequest;
import com.campania.ai.dto.ReportRequest;
import com.campania.ai.dto.ReportResponse;
import com.campania.ai.entity.AiReport;
import com.campania.ai.service.AiChartService;
import com.campania.ai.service.AiCurrentUserService;
import com.campania.ai.service.AiReportService;
import com.campania.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'LIDER')")
public class ElectoMapAiController {

	private final AiChartService chartService;
	private final AiReportService reportService;
	private final AiCurrentUserService currentUserService;

	@GetMapping("/charts/municipio/{nombre}")
	public ResponseEntity<ApiResponse<ChartData>> graficoMunicipio(@PathVariable String nombre) {
		return ResponseEntity.ok(ApiResponse.success("Datos del gráfico consultados correctamente.",
				chartService.municipio(nombre)));
	}

	@PostMapping("/charts/comparar")
	public ResponseEntity<ApiResponse<ChartData>> compararMunicipios(
			@Valid @RequestBody CompareChartRequest request) {
		return ResponseEntity.ok(ApiResponse.success("Datos comparativos consultados correctamente.",
				chartService.comparar(request)));
	}

	@PostMapping("/reports")
	public ResponseEntity<ApiResponse<ReportResponse>> generarInforme(
			@AuthenticationPrincipal UserDetails principal,
			@Valid @RequestBody ReportRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Informe generado correctamente.",
				reportService.generar(currentUserService.obtener(principal).getId(), request)));
	}

	@GetMapping("/reports/{id}")
	public ResponseEntity<byte[]> descargarInforme(
			@AuthenticationPrincipal UserDetails principal, @PathVariable Long id) {
		AiReport report = reportService.obtener(currentUserService.obtener(principal).getId(), id);
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
						.filename("electomap-informe-" + report.getId() + ".pdf", StandardCharsets.UTF_8)
						.build().toString())
				.body(report.getPdf());
	}
}
