package com.fundflow.waterfall;

import com.fundflow.fund.Investor;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

/** The waterfall result for one investor in one distribution. */
@Entity
public class DistributionItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Distribution distribution;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Investor investor;

	@Embedded
	private TierBreakdown tiers;

	protected DistributionItem() {
		// Required by JPA
	}

	DistributionItem(Distribution distribution, Investor investor, TierBreakdown tiers) {
		this.distribution = distribution;
		this.investor = investor;
		this.tiers = tiers;
	}

	public Investor getInvestor() {
		return investor;
	}

	public TierBreakdown getTiers() {
		return tiers;
	}

}
