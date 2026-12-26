package com.fundflow.fund;

public record FundResponse(Long id, String name, int vintageYear, boolean closed) {

	static FundResponse from(Fund fund) {
		return new FundResponse(fund.getId(), fund.getName(), fund.getVintageYear(), fund.isClosed());
	}

}
