package com.campania.repository;

import com.campania.entity.PasswordRecoveryToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface PasswordRecoveryTokenRepository extends JpaRepository<PasswordRecoveryToken, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select token from PasswordRecoveryToken token where token.tokenHash = :tokenHash")
	Optional<PasswordRecoveryToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);
}
