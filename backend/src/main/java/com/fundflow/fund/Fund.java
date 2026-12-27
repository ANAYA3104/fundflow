package com.fundflow.fund;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/** A private equity fund that investors commit money to. */
@Entity
public class Fund {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String name;

	private int vintageYear;

	private boolean closed;

	private LocalDate lastDistributionDate;

	private LocalDate endedOn;

	protected Fund() {
		// Required by JPA
	}

	public Fund(String name, int vintageYear) {
		this.name = name;
		this.vintageYear = vintageYear;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public int getVintageYear() {
		return vintageYear;
	}

	public boolean isClosed() {
		return closed;
	}

	/** Called by the first capital call. Later investors would need extra equalisation rules. */
	public void closeToNewCommitments() {
		this.closed = true;
	}

	/** The day the fund finished its life, or null while it is active. */
	public LocalDate getEndedOn() {
		return endedOn;
	}

	public void end(LocalDate date) {
		this.endedOn = date;
	}

	public LocalDate getLastDistributionDate() {
		return lastDistributionDate;
	}

	public void recordDistribution(LocalDate date) {
		this.lastDistributionDate = date;
	}

	/** True if a waterfall has already used the payments up to this date, so they must not change. */
	public boolean isSettledOn(LocalDate date) {
		return lastDistributionDate != null && !date.isAfter(lastDistributionDate);
	}

}
