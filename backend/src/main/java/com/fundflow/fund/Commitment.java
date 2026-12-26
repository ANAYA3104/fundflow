package com.fundflow.fund;

import java.math.BigDecimal;
import java.math.RoundingMode;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** The amount one investor has promised to one fund. */
@Entity
public class Commitment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Fund fund;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Investor investor;

	private BigDecimal amount;

	protected Commitment() {
		// Required by JPA
	}

	public Commitment(Fund fund, Investor investor, BigDecimal amount) {
		this.fund = fund;
		this.investor = investor;
		// Always 2 decimals. UNNECESSARY means: fail instead of silently rounding a promised amount.
		this.amount = amount.setScale(2, RoundingMode.UNNECESSARY);
	}

	public Long getId() {
		return id;
	}

	public Fund getFund() {
		return fund;
	}

	public Investor getInvestor() {
		return investor;
	}

	public BigDecimal getAmount() {
		return amount;
	}

}
