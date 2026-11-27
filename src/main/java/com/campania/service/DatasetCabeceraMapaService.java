package com.campania.service;

import com.campania.dto.cabecera.CabeceraDatasetMapaResponse;
import com.campania.dto.cabecera.AnalisisCoberturaCabecerasResponse;
import com.campania.dto.cabecera.AvancePartidoDatasetResponse;
import com.campania.dto.cabecera.ResumenGeneralDatasetMapaResponse;

import java.util.List;

public interface DatasetCabeceraMapaService {

	List<CabeceraDatasetMapaResponse> listarCabeceras();

	ResumenGeneralDatasetMapaResponse obtenerResumenGeneral();

	AnalisisCoberturaCabecerasResponse obtenerAnalisisCoberturaAdministrador();

	AvancePartidoDatasetResponse obtenerAvancePartidoAdministrador(String partido);
}
