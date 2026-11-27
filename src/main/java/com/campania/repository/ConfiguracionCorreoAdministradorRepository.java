package com.campania.repository;

import com.campania.entity.ConfiguracionCorreoAdministrador;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfiguracionCorreoAdministradorRepository
		extends JpaRepository<ConfiguracionCorreoAdministrador, Long> {

	Optional<ConfiguracionCorreoAdministrador> findByAdministrador_Id(Long administradorId);
}
