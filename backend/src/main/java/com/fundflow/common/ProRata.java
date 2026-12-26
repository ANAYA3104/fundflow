package com.fundflow.common;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Splits an amount between investors by size, so that the shares add up to exactly the amount. */
public final class ProRata {

	private ProRata() {
	}

	/** Returns one share per weight, in the same order. */
	public static List<BigDecimal> split(BigDecimal amount, List<BigDecimal> weights) {
		BigDecimal totalWeight = weights.stream().reduce(Money.ZERO, BigDecimal::add);
		List<BigDecimal> shares = weights.stream().map(weight -> Money.share(amount, weight, totalWeight)).toList();
		return addRemainder(amount, shares, weights, Collections.nCopies(weights.size(), amount));
	}

	/**
	 * Gives the rounding remainder to the largest investor. In the rare case that this would make the
	 * share negative or higher than its limit, the rest goes to the next largest.
	 */
	public static List<BigDecimal> addRemainder(BigDecimal amount, List<BigDecimal> shares,
			List<BigDecimal> weights, List<BigDecimal> limits) {
		List<BigDecimal> result = new ArrayList<>(shares);
		BigDecimal remainder = amount.subtract(shares.stream().reduce(Money.ZERO, BigDecimal::add));
		List<Integer> largestFirst = IntStream.range(0, weights.size()).boxed()
				.sorted(Comparator.comparing((Integer i) -> weights.get(i)).reversed())
				.toList();
		for (int i : largestFirst) {
			BigDecimal adjusted = result.get(i).add(remainder).max(Money.ZERO).min(limits.get(i));
			remainder = remainder.subtract(adjusted.subtract(result.get(i)));
			result.set(i, adjusted);
		}
		return result;
	}

}
