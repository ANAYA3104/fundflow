package com.fundflow.capitalcall;

import java.math.BigDecimal;

/** One line of the fund list: a fund with its totals. */
public record FundSummary(Long id, String name, int vintageYear, long investorCount, BigDecimal committed,
		BigDecimal called) {
}
