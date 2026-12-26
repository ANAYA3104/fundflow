package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import com.fundflow.common.Money;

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
		BigDecimal remainder = amount;
		for (Position position : positions) {
			BigDecimal target = Money.share(totalCalled, position.commitment(), totalCommitment);
			BigDecimal share = limit(target.subtract(position.alreadyCalled()), position.unfunded());
			shares.add(share);
			remainder = remainder.subtract(share);
		}

		// Step 2: give the rounding remainder to the largest investor. In the rare case that it would
		// break that investor's limit, the rest goes to the next largest.
		List<Integer> largestFirst = IntStream.range(0, positions.size()).boxed()
				.sorted(Comparator.comparing((Integer i) -> positions.get(i).commitment()).reversed())
				.toList();
		for (int i : largestFirst) {
			BigDecimal adjusted = limit(shares.get(i).add(remainder), positions.get(i).unfunded());
			remainder = remainder.subtract(adjusted.subtract(shares.get(i)));
			shares.set(i, adjusted);
		}
		return shares;
	}

	/** Keeps a share between 0 and the investor's unfunded commitment. */
	private static BigDecimal limit(BigDecimal share, BigDecimal unfunded) {
		return share.max(Money.ZERO).min(unfunded);
	}

}
