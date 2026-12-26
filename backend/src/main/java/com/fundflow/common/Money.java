package com.fundflow.common;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The money rules in one place: always 2 decimals, HALF_EVEN rounding. */
public final class Money {

	public static final BigDecimal ZERO = new BigDecimal("0.00");

	private Money() {
	}

	/** For amounts that must already be exact. Fails instead of silently rounding. */
	public static BigDecimal exact(BigDecimal amount) {
		return amount.setScale(2, RoundingMode.UNNECESSARY);
	}

	/** Calculates amount x part / whole, rounded to 2 decimals. */
	public static BigDecimal share(BigDecimal amount, BigDecimal part, BigDecimal whole) {
		return amount.multiply(part).divide(whole, 2, RoundingMode.HALF_EVEN);
	}

}
