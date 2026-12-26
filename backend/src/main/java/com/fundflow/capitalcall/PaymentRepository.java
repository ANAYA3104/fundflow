package com.fundflow.capitalcall;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PaymentRepository extends JpaRepository<Payment, Long> {

	Optional<Payment> findByIdempotencyKey(String idempotencyKey);

	List<Payment> findByItemIdOrderById(Long itemId);

	@Query("SELECT p.item.id FROM Payment p WHERE p.id = :paymentId")
	Optional<Long> findItemId(Long paymentId);

}
