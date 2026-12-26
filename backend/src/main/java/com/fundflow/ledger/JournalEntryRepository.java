package com.fundflow.ledger;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {

	Optional<JournalEntry> findByIdempotencyKey(String idempotencyKey);

	@EntityGraph(attributePaths = "lines")
	List<JournalEntry> findByFundIdOrderById(Long fundId);

	@Query("""
			SELECT new com.fundflow.ledger.AccountBalance(
			    l.account, SUM(l.debit), SUM(l.credit), SUM(l.debit) - SUM(l.credit))
			FROM JournalLine l
			WHERE l.journalEntry.fundId = :fundId
			GROUP BY l.account
			ORDER BY l.account""")
	List<AccountBalance> findBalances(Long fundId);

}
