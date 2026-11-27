package com.campania.service;

import com.campania.entity.Evento;
import com.campania.entity.Lider;

public interface EventoEmailService {

	void enviarInvitacion(Lider lider, Evento evento);
}
