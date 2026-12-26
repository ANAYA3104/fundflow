package com.fundflow.reconciliation;

/** What happened, or still has to happen, with a bank transaction. */
public enum ReviewStatus {

	/** A payment was recorded, automatically or by a person. */
	POSTED,

	/** A person has to decide. Nothing has been recorded yet. */
	NEEDS_REVIEW,

	/** No payment will be recorded, for example for a duplicate. */
	DISMISSED

}
