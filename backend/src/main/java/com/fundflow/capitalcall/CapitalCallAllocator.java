package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.fundflow.common.Money;
import com.fundflow.common.ProRata;

/**
 * Splits a capital call between investors. Plain Java with no database, so it is easy to test.
 *
 * <p>It works on the running total of all calls, not on each call alone. Otherwise the cents rounded
 * to the largest investor in every call would add up and push that investor over their commitment.
 */
final class CapitalCallAllocator {

	/** What one investor has promised, and how much of it was called before this call. */
	record Position(BigDecimal commitment, BigDecimal alreadyCalled) {

		BigDecimal unfunded() {
			return commitment.subtract(alreadyCalled);
		}

	}

	private CapitalCallAllocator() {
	}

	/** Returns one share per position, in the same order. The shares add up to exactly the amount. */
	static List<BigDecimal> allocate(BigDecimal amount, List<Position> positions) {
		BigDecimal totalCommitment = Money.ZERO;
		BigDecimal totalCalled = amount;
		BigDecimal totalUnfunded = Money.ZERO;
		for (Position position : positions) {
			totalCommitment = totalCommitment.add(position.commitment());
			totalCalled = totalCalled.add(position.alreadyCalled());
			totalUnfunded = totalUnfunded.add(position.unfunded());
		}
		if (amount.signum() <= 0 || amount.compareTo(totalUnfunded) > 0) {
			throw new IllegalArgumentException("Amount must be above 0 and at most " + totalUnfunded);
		}

		// Step 1: each investor's pro rata part of everything called so far, minus what they were already called
		List<BigDecimal> shares = new ArrayList<>();
		for (Position position : positions) {
			BigDecimal target = Money.share(totalCalled, position.commitment(), totalCommitment);
			BigDecimal share = target.subtract(position.alreadyCalled());
			shares.add(share.max(Money.ZERO).min(position.unfunded()));
		}

		// Step 2: give the rounding remainder to the largest investor, but never more than is unfunded
		return ProRata.addRemainder(amount, shares,
				positions.stream().map(Position::commitment).toList(),
				positions.stream().map(Position::unfunded).toList());
	}

}
