package com.fundflow.waterfall;

import java.math.BigDecimal;

import jakarta.persistence.Embeddable;

/**
 * How one investor's part of a distribution went through the four tiers. The first group is how much
 * each tier could take, the second group is how much it really took.
 */
@Embeddable
public record TierBreakdown(
		BigDecimal allocated,
		BigDecimal capitalDue,
		BigDecimal preferredDue,
		BigDecimal catchUpDue,

		BigDecimal returnOfCapital,
		BigDecimal preferredReturn,
		BigDecimal catchUp,
		BigDecimal investorSplit,
		BigDecimal gpSplit) {

	BigDecimal investorTotal() {
		return returnOfCapital.add(preferredReturn).add(investorSplit);
	}

	BigDecimal gpTotal() {
		return catchUp.add(gpSplit);
	}

}
