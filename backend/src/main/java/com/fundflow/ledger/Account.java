package com.fundflow.ledger;

/** The accounts used in the fund's books. */
public enum Account {

	/** Asset: money in the fund's bank account. */
	CASH,

	/** Asset: money called from investors but not received yet. */
	CAPITAL_CALLS_RECEIVABLE,

	/** Equity: capital the investors owe or have paid because of capital calls. */
	CONTRIBUTED_CAPITAL,

	/** Income: money received from the fund's investments, for example from selling a company. */
	INVESTMENT_PROCEEDS,

	/** Equity: capital and profit paid out to the investors. */
	DISTRIBUTIONS_TO_INVESTORS,

	/** Equity: the profit share (carried interest) paid out to the GP, the fund manager. */
	DISTRIBUTIONS_TO_GP

}
