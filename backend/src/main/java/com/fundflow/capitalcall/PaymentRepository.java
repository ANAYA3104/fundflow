package com.fundflow.capitalcall;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByIdempotencyKey(String idempotencyKey);

	List<Payment> findByItemIdOrderById(Long itemId);

	@Query("SELECT p.item.capitalCall.fund.id FROM Payment p WHERE p.id = :paymentId")
	Optional<Long> findFundId(Long paymentId);

	/** Payments up to and including a date. Reversed payments do not count. */
	@Query("""
			SELECT new com.fundflow.capitalcall.Contribution(
			    p.item.commitment.investor.id, p.paymentDate, p.amount)
			FROM Payment p
			WHERE p.item.capitalCall.fund.id = :fundId
			  AND p.paymentDate <= :date
			  AND p.reversedOn IS NULL
			ORDER BY p.paymentDate, p.id""")
	List<Contribution> findContributions(Long fundId, LocalDate date);

}
