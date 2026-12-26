package com.fundflow.reconciliation;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface BankStatementRepository extends JpaRepository<BankStatement, Long> {

	@EntityGraph(attributePaths = "transactions")
	List<BankStatement> findByFundIdOrderById(Long fundId);

}
