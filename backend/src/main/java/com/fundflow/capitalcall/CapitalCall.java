package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.fundflow.common.Money;
import com.fundflow.fund.Commitment;
import com.fundflow.fund.Fund;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

/** The fund asking its investors to pay part of what they promised. */
@Entity
public class CapitalCall {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Fund fund;

	private LocalDate callDate;

	private LocalDate dueDate;

	private BigDecimal totalAmount;

	private String idempotencyKey;

	@OneToMany(mappedBy = "capitalCall", cascade = CascadeType.PERSIST)
	@OrderBy("id")
	private List<CapitalCallItem> items = new ArrayList<>();

	protected CapitalCall() {
		// Required by JPA
	}

	CapitalCall(Fund fund, LocalDate callDate, LocalDate dueDate, BigDecimal totalAmount, String idempotencyKey) {
		this.fund = fund;
		this.callDate = callDate;
		this.dueDate = dueDate;
		this.totalAmount = Money.exact(totalAmount);
		this.idempotencyKey = idempotencyKey;
	}

	/** The call must be saved first, because its id is part of each item's payment reference. */
	void addItem(Commitment commitment, BigDecimal amount) {
		String reference = "CALL" + id + "-INV" + commitment.getInvestor().getId();
		items.add(new CapitalCallItem(this, commitment, reference, amount));
	}

	/** True if a repeated request asks for exactly the same call. */
	boolean matches(Long fundId, IssueCapitalCallRequest request) {
		return fund.getId().equals(fundId)
				&& callDate.equals(request.callDate())
				&& dueDate.equals(request.dueDate())
				&& totalAmount.compareTo(request.amount()) == 0;
	}

	public BigDecimal getPaidAmount() {
		return items.stream().map(CapitalCallItem::getPaidAmount).reduce(Money.ZERO, BigDecimal::add);
	}

	public PaymentStatus getStatus() {
		return PaymentStatus.of(getPaidAmount(), totalAmount);
	}

	public Long getId() {
		return id;
	}

	public Fund getFund() {
		return fund;
	}

	public LocalDate getCallDate() {
		return callDate;
	}

	public LocalDate getDueDate() {
		return dueDate;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public List<CapitalCallItem> getItems() {
		return items;
	}

}
