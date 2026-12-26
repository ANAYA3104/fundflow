package com.fundflow.waterfall;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.fundflow.common.Money;

/**
 * The waterfall for one investor. Plain Java with no database, so it is easy to test.
 *
 * <p>Feed it the investor's history in date order: every contribution and every distribution.
 * It remembers what the investor is still owed, so earlier distributions are taken into account.
 */
final class InvestorWaterfall {

	private static final BigDecimal ONE_PLUS_PREFERRED_RATE = new BigDecimal("1.08");

	private static final BigDecimal INVESTOR_SHARE = new BigDecimal("0.80");

	private static final BigDecimal GP_SHARE = new BigDecimal("0.20");

	private static final int DAYS_PER_YEAR = 365;

	private LocalDate lastDate;

	/** Capital paid in and not returned yet. */
	private BigDecimal capitalOwed = Money.ZERO;

	/** Capital plus preferred return still owed. Grows by 8% a year and is not rounded in between. */
	private BigDecimal capitalAndPreferredOwed = Money.ZERO;

	/** Profit paid out so far: the preferred return and the 80% split. */
	private BigDecimal investorProfit = Money.ZERO;

	/** Profit paid out so far to the GP: the catch-up and the 20% split. */
	private BigDecimal gpProfit = Money.ZERO;

	void contribute(LocalDate date, BigDecimal amount) {
		growTo(date);
		capitalOwed = capitalOwed.add(amount);
		capitalAndPreferredOwed = capitalAndPreferredOwed.add(amount);
	}

	TierBreakdown distribute(LocalDate date, BigDecimal amount) {
		growTo(date);
		BigDecimal remaining = amount;

		// Tier 1: return of contributed capital
		BigDecimal capitalDue = capitalOwed;
		BigDecimal returnOfCapital = remaining.min(capitalDue);
		remaining = remaining.subtract(returnOfCapital);

		// Tier 2: 8% preferred return
		BigDecimal preferredDue = Money.round(capitalAndPreferredOwed.subtract(capitalOwed));
		BigDecimal preferredReturn = remaining.min(preferredDue);
		remaining = remaining.subtract(preferredReturn);

		// Tier 3: the GP gets everything until it has 20% of the profit, counting earlier distributions
		BigDecimal catchUpDue = catchUpDue(investorProfit.add(preferredDue));
		BigDecimal catchUp = remaining.min(catchUpDue);
		remaining = remaining.subtract(catchUp);

		// Tier 4: 80/20. The GP gets "the rest", so no cent is lost to rounding.
		BigDecimal investorSplit = Money.round(remaining.multiply(INVESTOR_SHARE));
		BigDecimal gpSplit = remaining.subtract(investorSplit);

		capitalOwed = capitalOwed.subtract(returnOfCapital);
		boolean preferredFullyPaid = preferredReturn.compareTo(preferredDue) == 0;
		capitalAndPreferredOwed = preferredFullyPaid ? capitalOwed
				: capitalAndPreferredOwed.subtract(returnOfCapital).subtract(preferredReturn);
		investorProfit = investorProfit.add(preferredReturn).add(investorSplit);
		gpProfit = gpProfit.add(catchUp).add(gpSplit);

		return new TierBreakdown(amount, capitalDue, preferredDue, catchUpDue, returnOfCapital, preferredReturn,
				catchUp, investorSplit, gpSplit);
	}

	/** If the investor's profit is 80% of the total, the GP's 20% is a quarter of it (0.20 / 0.80). */
	private BigDecimal catchUpDue(BigDecimal investorProfitAfterTier2) {
		BigDecimal gpTarget = Money.share(investorProfitAfterTier2, GP_SHARE, INVESTOR_SHARE);
		return gpTarget.subtract(gpProfit).max(Money.ZERO);
	}

	/** Adds the preferred return for the days since the last event: balance x 1.08 ^ (days / 365). */
	private void growTo(LocalDate date) {
		if (lastDate != null) {
			long days = ChronoUnit.DAYS.between(lastDate, date);
			if (days < 0) {
				throw new IllegalArgumentException("Events must be in date order");
			}
			capitalAndPreferredOwed = capitalAndPreferredOwed.multiply(growthFactor(days), MathContext.DECIMAL128);
		}
		lastDate = date;
	}

	/**
	 * Whole years are exact. BigDecimal cannot calculate a fractional power, so only the factor for the
	 * part year uses double (about 15 correct digits). Money itself is never a double.
	 */
	private static BigDecimal growthFactor(long days) {
		BigDecimal wholeYears = ONE_PLUS_PREFERRED_RATE.pow((int) (days / DAYS_PER_YEAR), MathContext.DECIMAL128);
		double partYear = Math.pow(ONE_PLUS_PREFERRED_RATE.doubleValue(), (days % DAYS_PER_YEAR) / (double) DAYS_PER_YEAR);
		return wholeYears.multiply(BigDecimal.valueOf(partYear));
	}

}
