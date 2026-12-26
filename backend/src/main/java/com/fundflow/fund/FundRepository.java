package com.fundflow.fund;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FundRepository extends JpaRepository<Fund, Long> {

	boolean existsByNameIgnoreCase(String name);

}
