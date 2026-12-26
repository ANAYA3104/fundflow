package com.fundflow.waterfall;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.fundflow.common.Money;
import com.fundflow.fund.Fund;
import com.fundflow.fund.Investor;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

/** Proceeds, for example from selling a company, paid out through the waterfall. */
@Entity
public class Distribution {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Fund fund;

	private LocalDate distributionDate;

	private BigDecimal totalAmount;

	private String idempotencyKey;

	@OneToMany(mappedBy = "distribution", cascade = CascadeType.PERSIST)
	@OrderBy("id")
	private List<DistributionItem> items = new ArrayList<>();

	protected Distribution() {
		// Required by JPA
	}

	Distribution(Fund fund, LocalDate distributionDate, BigDecimal totalAmount, String idempotencyKey) {
		this.fund = fund;
		this.distributionDate = distributionDate;
		this.totalAmount = Money.exact(totalAmount);
		this.idempotencyKey = idempotencyKey;
	}

	void addItem(Investor investor, TierBreakdown tiers) {
		items.add(new DistributionItem(this, investor, tiers));
	}

	/** True if a repeated request asks for exactly the same distribution. */
	boolean matches(Long fundId, CreateDistributionRequest request) {
		return fund.getId().equals(fundId)
				&& distributionDate.equals(request.distributionDate())
				&& totalAmount.compareTo(request.amount()) == 0;
	}

	/** Adds up one tier over all investors, for example total(TierBreakdown::catchUp). */
	BigDecimal total(Function<TierBreakdown, BigDecimal> tier) {
		return items.stream().map(DistributionItem::getTiers).map(tier).reduce(Money.ZERO, BigDecimal::add);
	}

	public Long getId() {
		return id;
	}

	public Fund getFund() {
		return fund;
	}

	public LocalDate getDistributionDate() {
		return distributionDate;
	}

	public BigDecimal getTotalAmount() {
		return totalAmount;
	}

	public List<DistributionItem> getItems() {
		return items;
	}

}
