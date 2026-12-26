package com.fundflow.waterfall;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Each query also loads the items and investors, because every response shows them. */
interface DistributionRepository extends JpaRepository<Distribution, Long> {

	@EntityGraph(attributePaths = "items.investor")
	Optional<Distribution> findByIdempotencyKey(String idempotencyKey);

	@EntityGraph(attributePaths = "items.investor")
	Optional<Distribution> findWithItemsById(Long id);

	@EntityGraph(attributePaths = "items.investor")
	List<Distribution> findByFundIdOrderById(Long fundId);

}
