package com.fundflow.waterfall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Fast tests of the waterfall maths. The expected numbers were calculated separately, outside this app. */
class InvestorWaterfallTests {

	private static final LocalDate START = LocalDate.of(2025, 1, 1);

	private static final LocalDate ONE_YEAR = LocalDate.of(2026, 1, 1);

	private static final LocalDate TWO_YEARS = LocalDate.of(2027, 1, 1);

	private final InvestorWaterfall waterfall = new InvestorWaterfall();

	@BeforeEach
	void payInOneHundredMillion() {
		waterfall.contribute(START, money("100000000"));
	}

	/** The first row is the required example from the plan. The others stop inside each tier or on its edge. */
	@ParameterizedTest
	@CsvSource({
			// amount,  capital,   preferred, catch-up, investor 80%, GP 20%
			"150000000, 100000000, 16640000,  4160000,  23360000,     5840000",
			" 60000000,  60000000,        0,        0,         0,           0",
			"100000000, 100000000,        0,        0,         0,           0",
			"110000000, 100000000, 10000000,        0,         0,           0",
			"116640000, 100000000, 16640000,        0,         0,           0",
			"118000000, 100000000, 16640000,  1360000,         0,           0",
			"120800000, 100000000, 16640000,  4160000,         0,           0" })
	void fillsTheTiersInOrder(String amount, String capital, String preferred, String catchUp, String investorSplit,
			String gpSplit) {
		assertTiers(waterfall.distribute(TWO_YEARS, money(amount)), capital, preferred, catchUp, investorSplit,
				gpSplit);
	}

	@Test
	void requiredExampleGivesTheGpExactlyTwentyPercentOfTheProfit() {
		TierBreakdown result = waterfall.distribute(TWO_YEARS, money("150000000"));

		assertThat(result.investorTotal()).isEqualByComparingTo("140000000");
		assertThat(result.gpTotal()).isEqualByComparingTo("10000000");
	}

	@Test
	void secondDistributionContinuesAfterCapitalWasPartlyReturned() {
		assertTiers(waterfall.distribute(ONE_YEAR, money("50000000")), "50000000", "0", "0", "0", "0");
		// Owed after year 1: 108 - 50 = 58 million, which grows to 62.64 million
		assertTiers(waterfall.distribute(TWO_YEARS, money("100000000")),
				"50000000", "12640000", "3160000", "27360000", "6840000");
	}

	@Test
	void unpaidPreferredReturnKeepsGrowingUntilItIsPaid() {
		assertTiers(waterfall.distribute(ONE_YEAR, money("104000000")), "100000000", "4000000", "0", "0", "0");
		// The unpaid 4 million grows to 4.32 million. The catch-up counts all 8.32 million of preferred return.
		assertTiers(waterfall.distribute(TWO_YEARS, money("20000000")),
				"0", "4320000", "2080000", "10880000", "2720000");
		// Everything is settled, so later money goes straight to the 80/20 split
		assertTiers(waterfall.distribute(LocalDate.of(2028, 1, 1), money("1000")), "0", "0", "0", "800", "200");
	}

	@Test
	void preferredReturnStartsOnEachPaymentDate() {
		InvestorWaterfall twoPayments = new InvestorWaterfall();
		twoPayments.contribute(START, money("50000000"));
		twoPayments.contribute(ONE_YEAR, money("50000000"));

		assertTiers(twoPayments.distribute(TWO_YEARS, money("150000000")),
				"100000000", "12320000", "3080000", "27680000", "6920000");
	}

	@Test
	void partOfAYearUsesActualDaysAndRoundsToCents() {
		InvestorWaterfall halfYear = new InvestorWaterfall();
		halfYear.contribute(START, money("1000000"));

		assertTiers(halfYear.distribute(LocalDate.of(2025, 7, 2), money("1100000")), // 182 days
				"1000000", "39120.93", "9780.23", "40879.07", "10219.77");
	}

	@Test
	void eventsMustBeInDateOrder() {
		assertThatThrownBy(() -> waterfall.distribute(START.minusDays(1), money("1")))
				.isInstanceOf(IllegalArgumentException.class);
	}

	/** Many random histories. The fixed seed makes every run identical. */
	@Test
	void rulesHoldForManyRandomHistories() {
		Random random = new Random(42);
		for (int run = 0; run < 2_000; run++) {
			InvestorWaterfall investor = new InvestorWaterfall();
			LocalDate date = START;
			BigDecimal investorProfit = BigDecimal.ZERO;
			BigDecimal gpProfit = BigDecimal.ZERO;
			investor.contribute(date, randomMoney(random));
			for (int event = 0; event < 8; event++) {
				date = date.plusDays(random.nextInt(500));
				if (random.nextInt(3) == 0) {
					investor.contribute(date, randomMoney(random));
					continue;
				}
				BigDecimal amount = randomMoney(random);
				TierBreakdown result = investor.distribute(date, amount);

				assertThat(result.investorTotal().add(result.gpTotal())).isEqualByComparingTo(amount);
				assertThat(result.returnOfCapital()).isBetween(BigDecimal.ZERO, result.capitalDue());
				assertThat(result.preferredReturn()).isBetween(BigDecimal.ZERO, result.preferredDue());
				assertThat(result.catchUp()).isBetween(BigDecimal.ZERO, result.catchUpDue());

				investorProfit = investorProfit.add(result.preferredReturn()).add(result.investorSplit());
				gpProfit = gpProfit.add(result.gpTotal());
				// The GP never has more than 20% of the profit, apart from rounding of a few cents
				BigDecimal twentyPercent = investorProfit.add(gpProfit).multiply(new BigDecimal("0.20"));
				assertThat(gpProfit).isLessThanOrEqualTo(twentyPercent.add(new BigDecimal("0.05")));
			}
		}
	}

	private BigDecimal randomMoney(Random random) {
		return BigDecimal.valueOf(1 + random.nextInt(1_000_000), 2);
	}

	private void assertTiers(TierBreakdown result, String capital, String preferred, String catchUp,
			String investorSplit, String gpSplit) {
		assertThat(result.returnOfCapital()).as("return of capital").isEqualByComparingTo(capital);
		assertThat(result.preferredReturn()).as("preferred return").isEqualByComparingTo(preferred);
		assertThat(result.catchUp()).as("catch-up").isEqualByComparingTo(catchUp);
		assertThat(result.investorSplit()).as("investor split").isEqualByComparingTo(investorSplit);
		assertThat(result.gpSplit()).as("GP split").isEqualByComparingTo(gpSplit);
	}

	private BigDecimal money(String amount) {
		return new BigDecimal(amount).setScale(2);
	}

}
