package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fundflow.fund.Investor;

public record CapitalCallResponse(Long id, Long fundId, LocalDate callDate, LocalDate dueDate,
		BigDecimal totalAmount, BigDecimal paidAmount, PaymentStatus status, List<Item> items) {

	public record Item(Long id, Long investorId, String investorName, String reference, BigDecimal amount,
			BigDecimal paidAmount, PaymentStatus status) {

		static Item from(CapitalCallItem item) {
			Investor investor = item.getCommitment().getInvestor();
			return new Item(item.getId(), investor.getId(), investor.getName(), item.getReference(),
					item.getAmount(), item.getPaidAmount(), item.getStatus());
		}

	}

	static CapitalCallResponse from(CapitalCall call) {
		return new CapitalCallResponse(call.getId(), call.getFund().getId(), call.getCallDate(), call.getDueDate(),
				call.getTotalAmount(), call.getPaidAmount(), call.getStatus(),
				call.getItems().stream().map(Item::from).toList());
	}

}
