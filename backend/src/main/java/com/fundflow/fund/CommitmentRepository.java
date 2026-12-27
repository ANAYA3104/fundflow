package com.fundflow.fund;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommitmentRepository extends JpaRepository<Commitment, Long> {

	boolean existsByFundIdAndInvestorId(Long fundId, Long investorId);

	void deleteByFundId(Long fundId);

	@EntityGraph(attributePaths = "fund")
	List<Commitment> findByInvestorIdOrderById(Long investorId);

	/** Loads the investors in the same query, instead of one extra query per commitment. */
	@EntityGraph(attributePaths = "investor")
	List<Commitment> findByFundIdOrderById(Long fundId);

}
