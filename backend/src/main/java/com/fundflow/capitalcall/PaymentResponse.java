package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentResponse(Long id, Long itemId, BigDecimal amount, LocalDate paymentDate,
		LocalDate reversedOn) {

	static PaymentResponse from(Payment payment) {
		return new PaymentResponse(payment.getId(), payment.getItem().getId(), payment.getAmount(),
				payment.getPaymentDate(), payment.getReversedOn());
	}

}
