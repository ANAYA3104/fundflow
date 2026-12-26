package com.fundflow.ledger;

/** The accounts used in the fund's books. */
public enum Account {

	/** Asset: money in the fund's bank account. */
	CASH,

	/** Asset: money called from investors but not received yet. */
	CAPITAL_CALLS_RECEIVABLE,

	/** Equity: capital the investors owe or have paid because of capital calls. */
	CONTRIBUTED_CAPITAL

}
