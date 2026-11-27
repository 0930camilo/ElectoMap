package com.campania.ai.repository;

import com.campania.ai.entity.AiReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiReportRepository extends JpaRepository<AiReport, Long> {
	Optional<AiReport> findByIdAndUserId(Long id, Long userId);
}
