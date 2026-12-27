package com.fundflow.fund;

import java.time.LocalDate;

public record FundResponse(Long id, String name, int vintageYear, boolean closed, LocalDate endedOn) {

	static FundResponse from(Fund fund) {
		return new FundResponse(fund.getId(), fund.getName(), fund.getVintageYear(), fund.isClosed(),
				fund.getEndedOn());
	}

}
