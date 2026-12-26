package com.fundflow.capitalcall;

import java.math.BigDecimal;

/** Used for a whole capital call and for each investor's share of it. */
public enum PaymentStatus {

	ISSUED, PARTIALLY_PAID, PAID;

	static PaymentStatus of(BigDecimal paid, BigDecimal due) {
		if (paid.signum() == 0) {
			return ISSUED;
		}
		return paid.compareTo(due) < 0 ? PARTIALLY_PAID : PAID;
	}

}
