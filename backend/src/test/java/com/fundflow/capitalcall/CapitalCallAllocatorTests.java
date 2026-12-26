package com.fundflow.capitalcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import com.fundflow.capitalcall.CapitalCallAllocator.Position;
import org.junit.jupiter.api.Test;

/** Fast tests of the splitting maths. No Spring and no database. */
class CapitalCallAllocatorTests {

	@Test
	void splitsProRataByCommitment() {
		assertThat(allocate("1000", position("6000", "0"), position("4000", "0")))
				.containsExactly(money("600.00"), money("400.00"));
	}

	@Test
	void givesTheRoundingRemainderToTheLargestInvestor() {
		// Exact shares are 24.9975, 50.0050005 and 24.9975, which round to 100.01. The largest gives back 0.01.
		assertThat(allocate("100", position("4999", "0"), position("10000", "0"), position("4999", "0")))
				.containsExactly(money("25.00"), money("50.00"), money("25.00"));

		// Exact shares are 2.857..., 2.857... and 4.285..., which round to 10.01. The largest gives back 0.01.
		assertThat(allocate("10", position("200", "0"), position("200", "0"), position("300", "0")))
				.containsExactly(money("2.86"), money("2.86"), money("4.28"));
	}

	@Test
	void threeCallsNeverPushAnInvestorOverTheirCommitment() {
		// Splitting each call on its own would give the first investor 33.34 three times: 100.02 of 100.00
		assertThat(callRepeatedly(List.of("100.00", "100.00", "100.00"), List.of("100.00", "100.00", "100.00")))
				.containsExactly(money("100.00"), money("100.00"), money("100.00"));
	}

	@Test
	void smallestPossibleCallGoesToTheLargestInvestor() {
		assertThat(allocate("0.01", position("100", "0"), position("101", "0"), position("100", "0")))
				.containsExactly(money("0.00"), money("0.01"), money("0.00"));
	}

	@Test
	void rejectsMoreThanTheUnfundedCommitment() {
		assertThatThrownBy(() -> allocate("40.01", position("100", "60")))
				.isInstanceOf(IllegalArgumentException.class);
	}

	/** Tries many random funds. The fixed seed makes every run identical. */
	@Test
	void rulesHoldForManyRandomFunds() {
		Random random = new Random(42);
		for (int fund = 0; fund < 2_000; fund++) {
			List<Position> positions = new ArrayList<>();
			int investors = 1 + random.nextInt(8);
			for (int i = 0; i < investors; i++) {
				positions.add(new Position(BigDecimal.valueOf(1 + random.nextInt(500), 2), money("0.00")));
			}
			while (unfunded(positions).signum() > 0) {
				int unfundedCents = unfunded(positions).movePointRight(2).intValueExact();
				BigDecimal amount = BigDecimal.valueOf(1 + random.nextInt(unfundedCents), 2);
				positions = afterCall(amount, positions); // checks the rules
			}
		}
	}

	private List<BigDecimal> callRepeatedly(List<String> amounts, List<String> commitments) {
		List<Position> positions = commitments.stream().map(c -> position(c, "0.00")).toList();
		for (String amount : amounts) {
			positions = afterCall(money(amount), positions);
		}
		return positions.stream().map(Position::alreadyCalled).toList();
	}

	private List<Position> afterCall(BigDecimal amount, List<Position> positions) {
		List<BigDecimal> shares = CapitalCallAllocator.allocate(amount, positions);
		assertThat(shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo(amount);

		List<Position> result = new ArrayList<>();
		for (int i = 0; i < shares.size(); i++) {
			assertThat(shares.get(i)).isBetween(BigDecimal.ZERO, positions.get(i).unfunded());
			result.add(new Position(positions.get(i).commitment(),
					positions.get(i).alreadyCalled().add(shares.get(i))));
		}
		return result;
	}

	private BigDecimal unfunded(List<Position> positions) {
		return positions.stream().map(Position::unfunded).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private List<BigDecimal> allocate(String amount, Position... positions) {
		return CapitalCallAllocator.allocate(new BigDecimal(amount).setScale(2), List.of(positions));
	}

	private Position position(String commitment, String alreadyCalled) {
		return new Position(new BigDecimal(commitment).setScale(2), new BigDecimal(alreadyCalled).setScale(2));
	}

	private BigDecimal money(String amount) {
		return new BigDecimal(amount);
	}

}
