package com.fundflow.capitalcall;

import java.math.BigDecimal;

import com.fundflow.common.Money;
import com.fundflow.fund.Commitment;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** One investor's share of a capital call. */
@Entity
public class CapitalCallItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private CapitalCall capitalCall;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Commitment commitment;

	/** The investor quotes this on the bank transfer. Phase 5 uses it to match bank statements. */
	private String reference;

	private BigDecimal amount;

	private BigDecimal paidAmount = Money.ZERO;

	protected CapitalCallItem() {
		// Required by JPA
	}

	CapitalCallItem(CapitalCall capitalCall, Commitment commitment, String reference, BigDecimal amount) {
		this.capitalCall = capitalCall;
		this.commitment = commitment;
		this.reference = reference;
		this.amount = amount;
	}

	void addPayment(BigDecimal payment) {
		this.paidAmount = paidAmount.add(payment);
	}

	void removePayment(BigDecimal payment) {
		this.paidAmount = paidAmount.subtract(payment);
	}

	public BigDecimal getOutstandingAmount() {
		return amount.subtract(paidAmount);
	}

	public PaymentStatus getStatus() {
		return PaymentStatus.of(paidAmount, amount);
	}

	public Long getId() {
		return id;
	}

	public CapitalCall getCapitalCall() {
		return capitalCall;
	}

	public Commitment getCommitment() {
		return commitment;
	}

	public String getReference() {
		return reference;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public BigDecimal getPaidAmount() {
		return paidAmount;
	}

}
