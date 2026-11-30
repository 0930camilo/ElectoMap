package com.campania.service;

import com.campania.dto.evento.EventoRequest;
import com.campania.dto.evento.EventoResponse;
import com.campania.dto.evento.EventoEnvioResponse;
import com.campania.dto.evento.EventoVotantesEnvioResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EventoService {

	Page<EventoResponse> listar(Pageable pageable);

	EventoResponse buscarPorId(Long id);

	EventoResponse crear(EventoRequest request);

	EventoResponse actualizar(Long id, EventoRequest request);

	void eliminar(Long id);

	EventoEnvioResponse enviarALideres(Long eventoId, List<Long> liderIds);

	EventoEnvioResponse enviarPorSmsALideres(Long eventoId, List<Long> liderIds);

	EventoVotantesEnvioResponse enviarPorSmsAVotantesDeLideres(Long eventoId, List<Long> liderIds);
}
