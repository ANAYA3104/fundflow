package com.fundflow.ledger;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only: the ledger is written by money events, never directly by a user. */
@RestController
@RequestMapping("/api/funds/{fundId}")
public class LedgerController {

	private final LedgerService ledgerService;

	public LedgerController(LedgerService ledgerService) {
		this.ledgerService = ledgerService;
	}

	@GetMapping("/journal-entries")
	public List<JournalEntryResponse> listEntries(@PathVariable Long fundId) {
		return ledgerService.listEntries(fundId).stream().map(JournalEntryResponse::from).toList();
	}

	@GetMapping("/trial-balance")
	public List<AccountBalance> trialBalance(@PathVariable Long fundId) {
		return ledgerService.trialBalance(fundId);
	}

}
