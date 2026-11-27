package com.campania.ai.service;

import com.campania.ai.dto.ReportRequest;
import com.campania.ai.dto.ReportResponse;
import com.campania.ai.entity.AiReport;
import com.campania.ai.repository.AiReportRepository;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AiReportService {

	private final AiDataService dataService;
	private final AiReportRepository reportRepository;

	public AiReportService(AiDataService dataService, AiReportRepository reportRepository) {
		this.dataService = dataService;
		this.reportRepository = reportRepository;
	}

	@Transactional
	public ReportResponse generar(Long userId, ReportRequest request) {
		var stats = dataService.consultarMunicipio(request.municipio());
		if (stats == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No hay datos registrados para el municipio solicitado.");
		}
		String title = "Informe estadístico - " + stats.getMunicipio();
		AiReport report = reportRepository.save(new AiReport(userId, title, crearPdf(stats)));
		return new ReportResponse(report.getId(), report.getTitle(), report.getCreatedAt());
	}

	@Transactional(readOnly = true)
	public AiReport obtener(Long userId, Long reportId) {
		return reportRepository.findByIdAndUserId(reportId, userId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"No se encontró el informe."));
	}

	private byte[] crearPdf(com.campania.repository.VotanteRepository.MunicipioStats stats) {
		try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			PDPage page = new PDPage();
			document.addPage(page);
			try (PDPageContentStream content = new PDPageContentStream(document, page)) {
				content.beginText();
				content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD), 16);
				content.newLineAtOffset(50, 750);
				content.showText("Informe estadistico ElectoMap");
				content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
				List<String> lines = List.of(
						"Municipio: " + stats.getMunicipio(),
						"Generado: " + LocalDateTime.now(),
						"Votantes registrados vigentes: " + stats.getVotantes(),
						"Puestos de votacion distintos registrados: " + stats.getPuestos(),
						"Mesas distintas registradas: " + stats.getMesas(),
						"",
						"Conteos de registros ElectoMap; no son el censo electoral oficial.",
						"No hay datos de poblacion ni sexo o genero en el esquema actual."
				);
				for (String line : lines) {
					content.newLineAtOffset(0, -24);
					content.showText(line);
				}
				content.endText();
			}
			document.save(output);
			return output.toByteArray();
		} catch (IOException exception) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"No fue posible generar el informe PDF.");
		}
	}
}
