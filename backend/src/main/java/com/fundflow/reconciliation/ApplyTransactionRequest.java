package com.fundflow.reconciliation;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** The payment date is optional. Without it, the date on the bank statement is used. */
public record ApplyTransactionRequest(
		@NotNull Long itemId,
		@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount,
		LocalDate paymentDate) {
}
