package com.campania.repository;

import com.campania.entity.RedSocialAdministrador;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RedSocialAdministradorRepository extends JpaRepository<RedSocialAdministrador, Long> {
	Page<RedSocialAdministrador> findAllByAdministrador_Id(Long administradorId, Pageable pageable);
	List<RedSocialAdministrador> findAllByAdministrador_IdAndActivaTrueOrderByIdAsc(Long administradorId);
	Optional<RedSocialAdministrador> findByIdAndAdministrador_Id(Long id, Long administradorId);
	boolean existsByAdministrador_IdAndNombreIgnoreCase(Long administradorId, String nombre);
}

