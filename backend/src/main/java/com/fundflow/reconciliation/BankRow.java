package com.fundflow.reconciliation;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One valid row of the CSV file. */
record BankRow(String bankTxnId, LocalDate date, BigDecimal amount, String reference, String payerName) {
}
