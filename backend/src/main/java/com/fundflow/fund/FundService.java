package com.fundflow.fund;

import java.util.List;

import com.fundflow.common.ConflictException;
import com.fundflow.common.NotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for funds and the commitments made to them. */
@Service
@Transactional(readOnly = true)
public class FundService {

	private final FundRepository funds;

	private final CommitmentRepository commitments;

	private final InvestorService investorService;

	public FundService(FundRepository funds, CommitmentRepository commitments, InvestorService investorService) {
		this.funds = funds;
		this.commitments = commitments;
		this.investorService = investorService;
	}

	@Transactional
	public Fund createFund(CreateFundRequest request) {
		String name = request.name().strip();
		if (funds.existsByNameIgnoreCase(name)) {
			throw new ConflictException("A fund named '" + name + "' already exists");
		}
		return funds.save(new Fund(name, request.vintageYear()));
	}

	public List<Fund> listFunds() {
		return funds.findAll(Sort.by("id"));
	}

	public Fund getFund(Long id) {
		return funds.findById(id).orElseThrow(() -> new NotFoundException("Fund " + id + " not found"));
	}

	/**
	 * Locks the fund until the transaction ends, so changes to one fund happen one at a time.
	 * Every change starts here, so this is also where a fund that has ended becomes read-only.
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public Fund lockFund(Long id) {
		Fund fund = funds.findWithLockById(id).orElseThrow(() -> new NotFoundException("Fund " + id + " not found"));
		if (fund.getEndedOn() != null) {
			throw new ConflictException(fund.getName() + " was closed on " + fund.getEndedOn() + " and can only be read");
		}
		return fund;
	}

	/** Deletes a fund and its commitments, but only while it has no money history. The ledger must be kept. */
	@Transactional
	public void deleteFund(Long id) {
		Fund fund = lockFund(id);
		if (fund.isClosed()) {
			throw new ConflictException(fund.getName() + " has already called capital, so its records must be kept");
		}
		commitments.deleteByFundId(id);
		funds.delete(fund);
		try {
			funds.flush();
		}
		catch (DataIntegrityViolationException ex) { // only bank statements can still refer to the fund
			throw new ConflictException(fund.getName() + " has an uploaded bank statement, so its records must be kept");
		}
	}

	@Transactional
	public Commitment addCommitment(Long fundId, CreateCommitmentRequest request) {
		Fund fund = lockFund(fundId);
		if (fund.isClosed()) {
			throw new ConflictException("Fund " + fundId + " has already called capital and is closed to new commitments");
		}
		Investor investor = investorService.getInvestor(request.investorId());
		if (commitments.existsByFundIdAndInvestorId(fundId, investor.getId())) {
			throw new ConflictException(
					"Investor " + investor.getId() + " already has a commitment to fund " + fundId);
		}
		return commitments.save(new Commitment(fund, investor, request.amount()));
	}

	public List<Commitment> listCommitments(Long fundId) {
		getFund(fundId); // 404 for an unknown fund, instead of an empty list
		return commitments.findByFundIdOrderById(fundId);
	}

}
