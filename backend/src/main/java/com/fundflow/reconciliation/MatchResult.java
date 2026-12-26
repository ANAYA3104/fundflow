package com.fundflow.reconciliation;

/** What the app found when it compared a bank transaction with the capital calls. */
public enum MatchResult {

	/** The reference is known and the amount is exactly what is outstanding. */
	MATCHED,

	/** The reference is known but the investor paid less than is outstanding. */
	SHORT,

	/** The reference is known but the investor paid more than is outstanding. */
	EXCESS,

	/** No capital call in this fund has this reference. */
	UNKNOWN,

	/** This bank transaction was already imported. */
	DUPLICATE

}
