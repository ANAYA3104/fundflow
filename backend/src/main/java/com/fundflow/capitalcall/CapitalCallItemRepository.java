package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface CapitalCallItemRepository extends JpaRepository<CapitalCallItem, Long> {

	record CalledAmount(Long commitmentId, BigDecimal amount) {
	}

	/** Reads the item and makes other transactions wait for it (SELECT ... FOR UPDATE). */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<CapitalCallItem> findWithLockById(Long id);

	/** How much has been called so far from each investor in the fund. */
	@Query("""
			SELECT new com.fundflow.capitalcall.CapitalCallItemRepository$CalledAmount(
			    i.commitment.id, SUM(i.amount))
			FROM CapitalCallItem i
			WHERE i.capitalCall.fund.id = :fundId
			GROUP BY i.commitment.id""")
	List<CalledAmount> findCalledAmounts(Long fundId);

}
