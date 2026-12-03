package com.campania.repository;

import com.campania.entity.FraseLider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FraseLiderRepository extends JpaRepository<FraseLider, Long> {
	Page<FraseLider> findAllByAdministrador_Id(Long administradorId, Pageable pageable);
	Optional<FraseLider> findByIdAndAdministrador_Id(Long id, Long administradorId);
	List<FraseLider> findByAdministrador_IdAndActivaTrueOrderByIdAsc(Long administradorId);
	Optional<FraseLider> findFirstByAdministrador_IdAndPredeterminadaTrueAndActivaTrue(Long administradorId);
	boolean existsByAdministrador_IdAndTextoIgnoreCase(Long administradorId, String texto);
	List<FraseLider> findAllByAdministrador_Id(Long administradorId);
}
