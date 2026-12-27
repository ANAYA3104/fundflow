package com.fundflow.fund;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/investors")
public class InvestorController {

	private final InvestorService investorService;

	public InvestorController(InvestorService investorService) {
		this.investorService = investorService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public InvestorResponse createInvestor(@Valid @RequestBody CreateInvestorRequest request) {
		return InvestorResponse.from(investorService.createInvestor(request));
	}

	@GetMapping
	public List<InvestorResponse> listInvestors() {
		return investorService.listInvestors().stream().map(InvestorResponse::from).toList();
	}

	@GetMapping("/{id}")
	public InvestorResponse getInvestor(@PathVariable Long id) {
		return InvestorResponse.from(investorService.getInvestor(id));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteInvestor(@PathVariable Long id) {
		investorService.deleteInvestor(id);
	}

}
