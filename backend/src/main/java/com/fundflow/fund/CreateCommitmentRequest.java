package com.fundflow.fund;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateCommitmentRequest(
		@NotNull Long investorId,
		@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount) {
}
