package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fundflow.common.Money;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** Money received from an investor for one capital call. */
@Entity
public class Payment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "capital_call_item_id")
	private CapitalCallItem item;

	private BigDecimal amount;

	private LocalDate paymentDate;

	/** Empty unless the payment was a mistake and has been reversed. */
	private LocalDate reversedOn;

	private String idempotencyKey;

	protected Payment() {
		// Required by JPA
	}

	Payment(CapitalCallItem item, BigDecimal amount, LocalDate paymentDate, String idempotencyKey) {
		this.item = item;
		this.amount = Money.exact(amount);
		this.paymentDate = paymentDate;
		this.idempotencyKey = idempotencyKey;
	}

	/** True if a repeated request asks for exactly the same payment. */
	boolean matches(Long itemId, RecordPaymentRequest request) {
		return item.getId().equals(itemId)
				&& paymentDate.equals(request.paymentDate())
				&& amount.compareTo(request.amount()) == 0;
	}

	void markReversed(LocalDate date) {
		this.reversedOn = date;
	}

	/** Identifies this payment's entry in the ledger. */
	String ledgerKey() {
		return "payment:" + id;
	}

	public Long getId() {
		return id;
	}

	public CapitalCallItem getItem() {
		return item;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public LocalDate getPaymentDate() {
		return paymentDate;
	}

	public LocalDate getReversedOn() {
		return reversedOn;
	}

}
