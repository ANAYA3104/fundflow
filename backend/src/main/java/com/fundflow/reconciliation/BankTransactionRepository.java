package com.fundflow.reconciliation;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {

	/** Finds the first import of a bank transaction, not the later repeats of it. */
	Optional<BankTransaction> findByFundIdAndBankTxnIdAndResultNot(Long fundId, String bankTxnId, MatchResult result);

	List<BankTransaction> findByFundIdAndStatusOrderById(Long fundId, ReviewStatus status);

	@Query("SELECT t.fundId FROM BankTransaction t WHERE t.id = :transactionId")
	Optional<Long> findFundId(Long transactionId);

}
