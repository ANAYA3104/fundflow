package com.fundflow.fund;

import java.math.BigDecimal;

public record CommitmentResponse(Long id, Long fundId, Long investorId, String investorName, BigDecimal amount) {

	static CommitmentResponse from(Commitment commitment) {
		return new CommitmentResponse(commitment.getId(), commitment.getFund().getId(),
				commitment.getInvestor().getId(), commitment.getInvestor().getName(), commitment.getAmount());
	}

}
