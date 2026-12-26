package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface CapitalCallItemRepository extends JpaRepository<CapitalCallItem, Long> {

	record CalledAmount(Long commitmentId, BigDecimal amount) {
	}

	@Query("SELECT i.capitalCall.fund.id FROM CapitalCallItem i WHERE i.id = :itemId")
	Optional<Long> findFundId(Long itemId);

	@Query("SELECT i FROM CapitalCallItem i WHERE i.id = :itemId AND i.capitalCall.fund.id = :fundId")
	Optional<CapitalCallItem> findInFund(Long fundId, Long itemId);

	@Query("SELECT i FROM CapitalCallItem i WHERE i.reference = :reference AND i.capitalCall.fund.id = :fundId")
	Optional<CapitalCallItem> findInFundByReference(Long fundId, String reference);

	/** How much has been called so far from each investor in the fund. */
	@Query("""
			SELECT new com.fundflow.capitalcall.CapitalCallItemRepository$CalledAmount(
			    i.commitment.id, SUM(i.amount))
			FROM CapitalCallItem i
			WHERE i.capitalCall.fund.id = :fundId
			GROUP BY i.commitment.id""")
	List<CalledAmount> findCalledAmounts(Long fundId);

}
