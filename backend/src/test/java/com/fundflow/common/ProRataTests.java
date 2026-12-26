package com.fundflow.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

class ProRataTests {

	@Test
	void remainderGoesToTheLargest() {
		assertThat(ProRata.split(money("100.00"), List.of(money("1.00"), money("1.01"), money("1.00"))))
				.containsExactly(money("33.22"), money("33.56"), money("33.22"));
	}

	@Test
	void sharesAreNeverNegativeEvenForAFewCents() {
		// Each exact share is 0.00625, which rounds up to 0.01 for all eight: 0.03 too much
		List<BigDecimal> shares = ProRata.split(money("0.05"), Collections.nCopies(8, money("10.00")));

		assertThat(shares).allMatch(share -> share.signum() >= 0);
		assertThat(shares.stream().reduce(BigDecimal.ZERO, BigDecimal::add)).isEqualByComparingTo("0.05");
	}

	private BigDecimal money(String amount) {
		return new BigDecimal(amount);
	}

}
