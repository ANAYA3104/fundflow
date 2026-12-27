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
@RequestMapping("/api/funds")
public class FundController {

	private final FundService fundService;

	public FundController(FundService fundService) {
		this.fundService = fundService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public FundResponse createFund(@Valid @RequestBody CreateFundRequest request) {
		return FundResponse.from(fundService.createFund(request));
	}

	@GetMapping
	public List<FundResponse> listFunds() {
		return fundService.listFunds().stream().map(FundResponse::from).toList();
	}

	@GetMapping("/{id}")
	public FundResponse getFund(@PathVariable Long id) {
		return FundResponse.from(fundService.getFund(id));
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteFund(@PathVariable Long id) {
		fundService.deleteFund(id);
	}

	@PostMapping("/{fundId}/commitments")
	@ResponseStatus(HttpStatus.CREATED)
	public CommitmentResponse addCommitment(@PathVariable Long fundId,
			@Valid @RequestBody CreateCommitmentRequest request) {
		return CommitmentResponse.from(fundService.addCommitment(fundId, request));
	}

	@GetMapping("/{fundId}/commitments")
	public List<CommitmentResponse> listCommitments(@PathVariable Long fundId) {
		return fundService.listCommitments(fundId).stream().map(CommitmentResponse::from).toList();
	}

}
