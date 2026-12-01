package com.campania.service.impl;

import com.campania.entity.Cabecera;
import com.campania.entity.Rol;
import com.campania.entity.Usuario;
import com.campania.entity.Votante;
import com.campania.exception.ResourceNotFoundException;
import com.campania.repository.CabeceraRepository;
import com.campania.repository.UsuarioRepository;
import com.campania.repository.VotanteRepository;
import com.campania.service.ExportacionVotantesService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExportacionVotantesServiceImpl implements ExportacionVotantesService {

	private static final List<String> ENCABEZADOS =
			List.of("Documento", "Nombre", "Apellido", "Teléfono", "Puesto de votación", "Mesa");

	private final CabeceraRepository cabeceraRepository;
	private final UsuarioRepository usuarioRepository;
	private final VotanteRepository votanteRepository;

	@Override
	public byte[] exportarExcelPorCabecera() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || authentication.getAuthorities().stream()
				.noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}
		Usuario administrador = usuarioRepository.findByUsername(authentication.getName())
				.orElseThrow(() -> new ResourceNotFoundException("No se encontró el administrador autenticado."));
		if (administrador.getRol() != Rol.ADMIN) {
			throw new AccessDeniedException("Esta operación requiere permisos de administrador.");
		}

		List<Cabecera> cabeceras = cabeceraRepository.findAllByUsuario_Username(administrador.getUsername());
		List<Votante> votantes = votanteRepository.buscarVigentesDeAdministrador(
				administrador.getUsername(), administrador.getId());

		try (XSSFWorkbook workbook = new XSSFWorkbook();
			 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
			Map<Long, org.apache.poi.ss.usermodel.Sheet> hojas = new HashMap<>();
			Set<String> nombresHojas = new HashSet<>();
			for (Cabecera cabecera : cabeceras) {
				String nombreHoja = nombreHojaUnico(cabecera.getNombre(), nombresHojas);
				var hoja = workbook.createSheet(nombreHoja);
				crearEncabezados(hoja.createRow(0));
				hojas.put(cabecera.getId(), hoja);
			}

			if (hojas.isEmpty()) {
				var hoja = workbook.createSheet("Votantes");
				crearEncabezados(hoja.createRow(0));
			}

			Map<Long, Integer> siguienteFila = new HashMap<>();
			for (Long cabeceraId : hojas.keySet()) {
				siguienteFila.put(cabeceraId, 1);
			}
			for (Votante votante : votantes) {
				Long cabeceraId = votante.getLider().getCabecera().getId();
				org.apache.poi.ss.usermodel.Sheet hoja = hojas.get(cabeceraId);
				if (hoja != null) {
					int fila = siguienteFila.get(cabeceraId);
					crearFila(hoja.createRow(fila), votante);
					siguienteFila.put(cabeceraId, fila + 1);
				}
			}

			workbook.write(output);
			return output.toByteArray();
		} catch (IOException exception) {
			throw new IllegalStateException("No fue posible generar el archivo Excel de votantes.", exception);
		}
	}

	private String nombreHojaUnico(String nombre, Set<String> nombresUsados) {
		String base = WorkbookUtil.createSafeSheetName(nombre);
		if (base.isBlank()) {
			base = "Cabecera";
		}
		String candidato = base;
		int consecutivo = 2;
		while (!nombresUsados.add(candidato.toLowerCase(java.util.Locale.ROOT))) {
			String sufijo = " (" + consecutivo++ + ")";
			candidato = base.substring(0, Math.min(base.length(), 31 - sufijo.length())) + sufijo;
		}
		return candidato;
	}

	private void crearEncabezados(Row fila) {
		for (int columna = 0; columna < ENCABEZADOS.size(); columna++) {
			fila.createCell(columna).setCellValue(ENCABEZADOS.get(columna));
		}
	}

	private void crearFila(Row fila, Votante votante) {
		fila.createCell(0).setCellValue(votante.getNumeroDocumento());
		fila.createCell(1).setCellValue(votante.getNombres());
		fila.createCell(2).setCellValue(votante.getApellidos());
		fila.createCell(3).setCellValue(texto(votante.getTelefono()));
		fila.createCell(4).setCellValue(texto(votante.getPuestoVotacion()));
		fila.createCell(5).setCellValue(texto(votante.getMesaVotacion()));
	}

	private String texto(String valor) {
		return valor == null ? "" : valor;
	}
}
