package com.fundflow.waterfall;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PreviewDistributionRequest(
		@NotNull LocalDate distributionDate,
		@NotNull @Positive @Digits(integer = 17, fraction = 2) BigDecimal amount) {
}
