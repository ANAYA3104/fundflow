package com.fundflow.capitalcall;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Each query also loads the items and investors, because every response shows them. */
interface CapitalCallRepository extends JpaRepository<CapitalCall, Long> {

	@EntityGraph(attributePaths = "items.commitment.investor")
	Optional<CapitalCall> findByIdempotencyKey(String idempotencyKey);

	@EntityGraph(attributePaths = "items.commitment.investor")
	Optional<CapitalCall> findWithItemsById(Long id);

	@EntityGraph(attributePaths = "items.commitment.investor")
	List<CapitalCall> findByFundIdOrderById(Long fundId);

}
