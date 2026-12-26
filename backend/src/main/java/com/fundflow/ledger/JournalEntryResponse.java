package com.fundflow.ledger;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record JournalEntryResponse(Long id, LocalDate entryDate, String description, Long reversalOfId,
		List<Line> lines) {

	public record Line(Account account, Long investorId, BigDecimal debit, BigDecimal credit) {
	}

	static JournalEntryResponse from(JournalEntry entry) {
		List<Line> lines = entry.getLines().stream()
				.map(line -> new Line(line.getAccount(), line.getInvestorId(), line.getDebit(), line.getCredit()))
				.toList();
		return new JournalEntryResponse(entry.getId(), entry.getEntryDate(), entry.getDescription(),
				entry.getReversalOfId(), lines);
	}

}
