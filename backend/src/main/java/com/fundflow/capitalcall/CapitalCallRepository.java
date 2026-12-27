package com.fundflow.capitalcall;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Queries for calls also load the items and investors, because every response shows them. */
interface CapitalCallRepository extends JpaRepository<CapitalCall, Long> {

	@EntityGraph(attributePaths = "items.commitment.investor")
	Optional<CapitalCall> findByIdempotencyKey(String idempotencyKey);

	@EntityGraph(attributePaths = "items.commitment.investor")
	Optional<CapitalCall> findWithItemsById(Long id);

	@EntityGraph(attributePaths = "items.commitment.investor")
	List<CapitalCall> findByFundIdOrderById(Long fundId);

	/** All funds with their totals in one query, so the fund list stays fast with many funds. */
	@Query("""
			SELECT new com.fundflow.capitalcall.FundSummary(f.id, f.name, f.vintageYear,
			    (SELECT COUNT(c) FROM Commitment c WHERE c.fund = f),
			    (SELECT COALESCE(SUM(c.amount), 0BD) FROM Commitment c WHERE c.fund = f),
			    (SELECT COALESCE(SUM(k.totalAmount), 0BD) FROM CapitalCall k WHERE k.fund = f), f.endedOn)
			FROM Fund f
			ORDER BY f.id""")
	List<FundSummary> findFundSummaries();

}
