package com.fundflow.waterfall;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fundflow.common.Money;

/** The id is empty for a preview, because a preview is not saved. */
public record DistributionResponse(Long id, Long fundId, LocalDate distributionDate, BigDecimal totalAmount,
		Totals totals, List<InvestorResult> investors) {

	/** Fund totals per tier. */
	public record Totals(BigDecimal returnOfCapital, BigDecimal preferredReturn, BigDecimal catchUp,
			BigDecimal investorSplit, BigDecimal gpSplit, BigDecimal investorTotal, BigDecimal gpTotal) {
	}

	public record InvestorResult(Long investorId, String investorName, BigDecimal allocated,
			BigDecimal investorTotal, BigDecimal gpTotal, List<Step> steps) {
	}

	/** One tier: what was available, who got what, and what was left for the next tier. */
	public record Step(int step, String name, String explanation, BigDecimal available, BigDecimal toInvestor,
			BigDecimal toGp, BigDecimal remaining) {
	}

	static DistributionResponse from(Distribution distribution) {
		Totals totals = new Totals(distribution.total(TierBreakdown::returnOfCapital),
				distribution.total(TierBreakdown::preferredReturn), distribution.total(TierBreakdown::catchUp),
				distribution.total(TierBreakdown::investorSplit), distribution.total(TierBreakdown::gpSplit),
				distribution.total(TierBreakdown::investorTotal), distribution.total(TierBreakdown::gpTotal));
		return new DistributionResponse(distribution.getId(), distribution.getFund().getId(),
				distribution.getDistributionDate(), distribution.getTotalAmount(), totals,
				distribution.getItems().stream().map(DistributionResponse::investorResult).toList());
	}

	private static InvestorResult investorResult(DistributionItem item) {
		TierBreakdown tiers = item.getTiers();
		return new InvestorResult(item.getInvestor().getId(), item.getInvestor().getName(), tiers.allocated(),
				tiers.investorTotal(), tiers.gpTotal(), steps(tiers));
	}

	private static List<Step> steps(TierBreakdown tiers) {
		Step capital = step(1, "Return of capital",
				"The investor is owed " + Money.format(tiers.capitalDue()) + " of contributed capital",
				tiers.allocated(), tiers.returnOfCapital(), Money.ZERO);
		Step preferred = step(2, "Preferred return",
				"The investor is owed " + Money.format(tiers.preferredDue()) + " of 8% yearly preferred return",
				capital.remaining(), tiers.preferredReturn(), Money.ZERO);
		Step catchUp = step(3, "GP catch-up",
				"The GP needs " + Money.format(tiers.catchUpDue()) + " to reach 20% of the profit distributed",
				preferred.remaining(), Money.ZERO, tiers.catchUp());
		Step split = step(4, "80/20 split",
				"Whatever is left goes 80% to the investor and 20% to the GP",
				catchUp.remaining(), tiers.investorSplit(), tiers.gpSplit());
		return List.of(capital, preferred, catchUp, split);
	}

	private static Step step(int number, String name, String explanation, BigDecimal available,
			BigDecimal toInvestor, BigDecimal toGp) {
		return new Step(number, name, explanation, available, toInvestor, toGp,
				available.subtract(toInvestor).subtract(toGp));
	}

}
