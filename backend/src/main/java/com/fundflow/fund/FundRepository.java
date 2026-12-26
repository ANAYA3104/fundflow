package com.fundflow.fund;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface FundRepository extends JpaRepository<Fund, Long> {

	boolean existsByNameIgnoreCase(String name);

	/** Reads the fund and makes other transactions wait for it (SELECT ... FOR UPDATE). */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<Fund> findWithLockById(Long id);

}
