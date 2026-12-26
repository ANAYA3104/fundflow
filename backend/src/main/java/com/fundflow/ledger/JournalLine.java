package com.fundflow.ledger;

import java.math.BigDecimal;

import com.fundflow.common.Money;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/** One side of a journal entry: a debit or a credit on one account. */
@Entity
public class JournalLine {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "journal_entry_id")
	private JournalEntry journalEntry;

	@Enumerated(EnumType.STRING)
	private Account account;

	private Long investorId;

	private BigDecimal debit;

	private BigDecimal credit;

	protected JournalLine() {
		// Required by JPA
	}

	private JournalLine(Account account, Long investorId, BigDecimal debit, BigDecimal credit) {
		this.account = account;
		this.investorId = investorId;
		this.debit = debit;
		this.credit = credit;
	}

	public static JournalLine debit(Account account, Long investorId, BigDecimal amount) {
		return new JournalLine(account, investorId, Money.exact(amount), Money.ZERO);
	}

	public static JournalLine credit(Account account, Long investorId, BigDecimal amount) {
		return new JournalLine(account, investorId, Money.ZERO, Money.exact(amount));
	}

	/** The same line with debit and credit swapped, which cancels it out. */
	JournalLine opposite() {
		return new JournalLine(account, investorId, credit, debit);
	}

	void attachTo(JournalEntry entry) {
		this.journalEntry = entry;
	}

	public Account getAccount() {
		return account;
	}

	public Long getInvestorId() {
		return investorId;
	}

	public BigDecimal getDebit() {
		return debit;
	}

	public BigDecimal getCredit() {
		return credit;
	}

}
