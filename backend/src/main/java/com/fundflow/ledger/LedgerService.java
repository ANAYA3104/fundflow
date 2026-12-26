package com.fundflow.ledger;

import java.time.LocalDate;
import java.util.List;

import com.fundflow.fund.FundService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** The only way to write to the ledger. Entries can be added, never edited or deleted. */
@Service
public class LedgerService {

	private final JournalEntryRepository entries;

	private final FundService fundService;

	public LedgerService(JournalEntryRepository entries, FundService fundService) {
		this.entries = entries;
		this.fundService = fundService;
	}

	/**
	 * Records one money event. MANDATORY means the caller must already be in a transaction,
	 * so the event and its journal entry are saved together or not at all.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void post(Long fundId, LocalDate date, String description, String idempotencyKey,
			List<JournalLine> lines) {
		entries.save(new JournalEntry(fundId, date, description, idempotencyKey, null, lines));
	}

	/** Cancels an earlier entry by posting the same lines with debits and credits swapped. */
	@Transactional(propagation = Propagation.MANDATORY)
	public void reverse(String originalKey, LocalDate date, String description) {
		JournalEntry original = entries.findByIdempotencyKey(originalKey)
				.orElseThrow(() -> new IllegalStateException("No journal entry with key " + originalKey));
		List<JournalLine> oppositeLines = original.getLines().stream().map(JournalLine::opposite).toList();
		entries.save(new JournalEntry(original.getFundId(), date, description, "reversal:" + originalKey,
				original.getId(), oppositeLines));
	}

	@Transactional(readOnly = true)
	public List<JournalEntry> listEntries(Long fundId) {
		fundService.getFund(fundId);
		return entries.findByFundIdOrderById(fundId);
	}

	@Transactional(readOnly = true)
	public List<AccountBalance> trialBalance(Long fundId) {
		fundService.getFund(fundId);
		return entries.findBalances(fundId);
	}

}
