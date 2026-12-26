package com.fundflow.ledger;

import java.math.BigDecimal;

/** Totals for one account. A positive balance is a debit balance, a negative one a credit balance. */
public record AccountBalance(Account account, BigDecimal totalDebit, BigDecimal totalCredit, BigDecimal balance) {
}
