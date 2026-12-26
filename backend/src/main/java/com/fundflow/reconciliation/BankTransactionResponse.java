package com.fundflow.reconciliation;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BankTransactionResponse(Long id, String bankTxnId, LocalDate date, BigDecimal amount,
		String reference, String payerName, MatchResult result, ReviewStatus status, String note, Long paymentId) {

	static BankTransactionResponse from(BankTransaction transaction) {
		return new BankTransactionResponse(transaction.getId(), transaction.getBankTxnId(),
				transaction.getTransactionDate(), transaction.getAmount(), transaction.getReference(),
				transaction.getPayerName(), transaction.getResult(), transaction.getStatus(), transaction.getNote(),
				transaction.getPaymentId());
	}

}
