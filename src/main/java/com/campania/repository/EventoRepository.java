package com.campania.repository;

import com.campania.entity.Evento;
import com.campania.repository.chat.ChatEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long> {

	Page<Evento> findAllByAdministrador_Id(Long administradorId, Pageable pageable);

	Optional<Evento> findByIdAndAdministrador_Id(Long id, Long administradorId);

	List<ChatEvento> findTop5ByAdministrador_IdAndFechaHoraGreaterThanEqualOrderByFechaHoraAsc(
			Long administradorId, LocalDateTime desde);
}
