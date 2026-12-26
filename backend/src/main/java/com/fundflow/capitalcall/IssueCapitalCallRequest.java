package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** The idempotency key is chosen by the client. Sending the same key again never creates a second call. */
public record IssueCapitalCallRequest(
		@NotBlank @Size(max = 100) String idempotencyKey,
		@NotNull LocalDate callDate,
		@NotNull LocalDate dueDate,
		@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount) {
}
