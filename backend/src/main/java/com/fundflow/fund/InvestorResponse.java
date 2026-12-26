package com.fundflow.fund;

public record InvestorResponse(Long id, String name, String email) {

	static InvestorResponse from(Investor investor) {
		return new InvestorResponse(investor.getId(), investor.getName(), investor.getEmail());
	}

}
