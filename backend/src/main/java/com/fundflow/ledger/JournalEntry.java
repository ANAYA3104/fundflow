package com.fundflow.ledger;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.fundflow.common.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

/** A balanced record of one money event. It has no setters because entries never change. */
@Entity
public class JournalEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long fundId;

	private LocalDate entryDate;

	private String description;

	private String idempotencyKey;

	private Long reversalOfId;

	@OneToMany(mappedBy = "journalEntry", cascade = CascadeType.PERSIST)
	@OrderBy("id")
	private List<JournalLine> lines = new ArrayList<>();

	protected JournalEntry() {
		// Required by JPA
	}

	JournalEntry(Long fundId, LocalDate entryDate, String description, String idempotencyKey, Long reversalOfId,
			List<JournalLine> lines) {
		BigDecimal debits = total(lines, JournalLine::getDebit);
		BigDecimal credits = total(lines, JournalLine::getCredit);
		if (lines.isEmpty() || debits.compareTo(credits) != 0) {
			throw new IllegalArgumentException(
					"Journal entry is not balanced: debits " + debits + ", credits " + credits);
		}
		this.fundId = fundId;
		this.entryDate = entryDate;
		this.description = description;
		this.idempotencyKey = idempotencyKey;
		this.reversalOfId = reversalOfId;
		this.lines.addAll(lines);
		this.lines.forEach(line -> line.attachTo(this));
	}

	private static BigDecimal total(List<JournalLine> lines, Function<JournalLine, BigDecimal> side) {
		return lines.stream().map(side).reduce(Money.ZERO, BigDecimal::add);
	}

	public Long getId() {
		return id;
	}

	public Long getFundId() {
		return fundId;
	}

	public LocalDate getEntryDate() {
		return entryDate;
	}

	public String getDescription() {
		return description;
	}

	public Long getReversalOfId() {
		return reversalOfId;
	}

	public List<JournalLine> getLines() {
		return lines;
	}

}
