package com.fundflow.fund;

import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestorRepository extends JpaRepository<Investor, Long> {

	boolean existsByEmailIgnoreCase(String email);

}
