package com.fundflow.reconciliation;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** One row of a bank statement, and what was decided about it. */
@Entity
public class BankTransaction {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private BankStatement bankStatement;

	private Long fundId;

	private String bankTxnId;

	private LocalDate transactionDate;

	private BigDecimal amount;

	private String reference;

	private String payerName;

	@Enumerated(EnumType.STRING)
	private MatchResult result;

	@Enumerated(EnumType.STRING)
	private ReviewStatus status;

	/** Explains the decision in words. */
	private String note;

	private Long paymentId;

	protected BankTransaction() {
		// Required by JPA
	}

	BankTransaction(BankStatement bankStatement, BankRow row, MatchResult result) {
		this.bankStatement = bankStatement;
		this.fundId = bankStatement.getFundId();
		this.bankTxnId = row.bankTxnId();
		this.transactionDate = row.date();
		this.amount = row.amount();
		this.reference = row.reference();
		this.payerName = row.payerName();
		this.result = result;
	}

	void posted(Long paymentId, String note) {
		this.status = ReviewStatus.POSTED;
		this.paymentId = paymentId;
		this.note = note;
	}

	void needsReview(String note) {
		this.status = ReviewStatus.NEEDS_REVIEW;
		this.note = note;
	}

	void dismissed(String note) {
		this.status = ReviewStatus.DISMISSED;
		this.note = note;
	}

	/** Used for repeats: false means the bank sent the same id with different details. */
	boolean hasSameDetailsAs(BankRow row) {
		return transactionDate.equals(row.date()) && amount.compareTo(row.amount()) == 0
				&& reference.equals(row.reference());
	}

	public Long getId() {
		return id;
	}

	public Long getFundId() {
		return fundId;
	}

	public String getBankTxnId() {
		return bankTxnId;
	}

	public LocalDate getTransactionDate() {
		return transactionDate;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getReference() {
		return reference;
	}

	public String getPayerName() {
		return payerName;
	}

	public MatchResult getResult() {
		return result;
	}

	public ReviewStatus getStatus() {
		return status;
	}

	public String getNote() {
		return note;
	}

	public Long getPaymentId() {
		return paymentId;
	}

}
