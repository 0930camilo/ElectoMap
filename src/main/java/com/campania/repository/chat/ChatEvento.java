package com.campania.repository.chat;

import java.time.LocalDateTime;

public interface ChatEvento {

	String getTitulo();

	String getTipo();

	LocalDateTime getFechaHora();

	String getLugar();
}
