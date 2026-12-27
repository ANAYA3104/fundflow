package com.fundflow.closing;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fundflow.capitalcall.CapitalCallService;
import com.fundflow.common.ConflictException;
import com.fundflow.common.Money;
import com.fundflow.fund.Fund;
import com.fundflow.fund.FundService;
import com.fundflow.reconciliation.ReconciliationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Closes a fund that has finished its life. Its records stay, but nothing in it can change any more. */
@Service
public class FundClosingService {

	private final FundService fundService;

	private final CapitalCallService capitalCallService;

	private final ReconciliationService reconciliationService;

	public FundClosingService(FundService fundService, CapitalCallService capitalCallService,
			ReconciliationService reconciliationService) {
		this.fundService = fundService;
		this.capitalCallService = capitalCallService;
		this.reconciliationService = reconciliationService;
	}

	@Transactional
	public void closeFund(Long fundId, LocalDate date) {
		Fund fund = fundService.lockFund(fundId);
		if (!fund.isClosed()) {
			throw new ConflictException(fund.getName() + " has never called capital, so delete it instead of closing it");
		}
		if (fund.getLastDistributionDate() != null && date.isBefore(fund.getLastDistributionDate())) {
			throw new ConflictException(
					"The closing date cannot be before the last distribution on " + fund.getLastDistributionDate());
		}
		BigDecimal outstanding = outstanding(fundId);
		if (outstanding.signum() > 0) {
			throw new ConflictException("Investors still owe " + Money.format(outstanding) + " on capital calls");
		}
		if (!reconciliationService.listNeedsReview(fundId).isEmpty()) {
			throw new ConflictException("A bank transfer is still waiting for a decision");
		}
		fund.end(date);
	}

	private BigDecimal outstanding(Long fundId) {
		return capitalCallService.listCalls(fundId).stream()
				.map(call -> call.getTotalAmount().subtract(call.getPaidAmount()))
				.reduce(Money.ZERO, BigDecimal::add);
	}

}
