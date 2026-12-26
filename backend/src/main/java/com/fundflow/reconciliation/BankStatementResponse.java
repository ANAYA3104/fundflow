package com.fundflow.reconciliation;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record BankStatementResponse(Long id, Long fundId, String fileName, Instant uploadedAt,
		Map<MatchResult, Integer> summary, List<BankTransactionResponse> transactions) {

	static BankStatementResponse from(BankStatement statement) {
		Map<MatchResult, Integer> summary = new EnumMap<>(MatchResult.class);
		for (MatchResult result : MatchResult.values()) {
			summary.put(result, 0);
		}
		statement.getTransactions().forEach(transaction -> summary.merge(transaction.getResult(), 1, Integer::sum));
		return new BankStatementResponse(statement.getId(), statement.getFundId(), statement.getFileName(),
				statement.getUploadedAt(), summary,
				statement.getTransactions().stream().map(BankTransactionResponse::from).toList());
	}

}
