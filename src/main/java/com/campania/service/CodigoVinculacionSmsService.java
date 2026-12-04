package com.campania.service;

import com.campania.dto.sms.CodigoVinculacionSmsResponse;
import com.campania.dto.sms.ValidarCodigoSmsResponse;

public interface CodigoVinculacionSmsService {
	CodigoVinculacionSmsResponse generarCodigo();
	CodigoVinculacionSmsResponse configurarNumeroSalida(String numeroSalida);
	ValidarCodigoSmsResponse validarCodigo(String codigo);
}

