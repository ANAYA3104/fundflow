package com.fundflow.fund;

import java.util.List;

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

	public InvestorService(InvestorRepository investors) {
		this.investors = investors;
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

}
