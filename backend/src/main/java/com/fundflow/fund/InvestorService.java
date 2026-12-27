package com.fundflow.fund;

import java.util.List;
import java.util.stream.Collectors;

import com.fundflow.common.ConflictException;
import com.fundflow.common.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for investors. */
@Service
@Transactional(readOnly = true)
public class InvestorService {

	private final InvestorRepository investors;

	private final CommitmentRepository commitments;

	public InvestorService(InvestorRepository investors, CommitmentRepository commitments) {
		this.investors = investors;
		this.commitments = commitments;
	}

	@Transactional
	public Investor createInvestor(CreateInvestorRequest request) {
		if (investors.existsByEmailIgnoreCase(request.email())) {
			throw new ConflictException("An investor with email '" + request.email() + "' already exists");
		}
		return investors.save(new Investor(request.name().strip(), request.email()));
	}

	public List<Investor> listInvestors() {
		return investors.findAll(Sort.by("id"));
	}

	public Investor getInvestor(Long id) {
		return investors.findById(id).orElseThrow(() -> new NotFoundException("Investor " + id + " not found"));
	}

	/** Deletes an investor who has promised nothing to any fund. */
	@Transactional
	public void deleteInvestor(Long id) {
		Investor investor = getInvestor(id);
		List<Commitment> promises = commitments.findByInvestorIdOrderById(id);
		if (!promises.isEmpty()) {
			String fundNames = promises.stream().map(promise -> promise.getFund().getName()).collect(Collectors.joining(", "));
			throw new ConflictException(investor.getName() + " has a commitment to " + fundNames + ", so it must be kept");
		}
		investors.delete(investor);
	}

}
