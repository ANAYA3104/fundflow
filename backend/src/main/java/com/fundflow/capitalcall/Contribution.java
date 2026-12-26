package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Capital that an investor has really paid in. Other modules use this instead of the Payment entity. */
public record Contribution(Long investorId, LocalDate date, BigDecimal amount) {
}
