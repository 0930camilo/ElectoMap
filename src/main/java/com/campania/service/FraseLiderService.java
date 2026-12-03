package com.campania.service;

import com.campania.dto.frase.FraseLiderRequest;
import com.campania.dto.frase.FraseLiderResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FraseLiderService {
	Page<FraseLiderResponse> listar(Pageable pageable);
	FraseLiderResponse buscarPorId(Long id);
	FraseLiderResponse crear(FraseLiderRequest request);
	FraseLiderResponse actualizar(Long id, FraseLiderRequest request);
	void eliminar(Long id);
	String obtenerFraseAleatoria(Long administradorId);
	String obtenerFrasePorId(Long id);
}
