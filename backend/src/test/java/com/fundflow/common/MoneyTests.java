package com.fundflow.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyTests {

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"0            | ₹0.00",
			"999.5        | ₹999.50",
			"1000         | ₹1,000.00",
			"100000       | ₹1,00,000.00",
			"16640000     | ₹1,66,40,000.00",
			"1500000000   | ₹1,50,00,00,000.00",
			"-250000.05   | -₹2,50,000.05",
	})
	void formatsWithIndianCommas(BigDecimal amount, String expected) {
		assertThat(Money.format(amount)).isEqualTo(expected);
	}

}
