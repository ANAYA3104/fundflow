package com.fundflow.capitalcall;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CapitalCallController {

	private final CapitalCallService capitalCallService;

	private final PaymentService paymentService;

	public CapitalCallController(CapitalCallService capitalCallService, PaymentService paymentService) {
		this.capitalCallService = capitalCallService;
		this.paymentService = paymentService;
	}

	@PostMapping("/funds/{fundId}/capital-calls")
	@ResponseStatus(HttpStatus.CREATED)
	public CapitalCallResponse issueCall(@PathVariable Long fundId,
			@Valid @RequestBody IssueCapitalCallRequest request) {
		return CapitalCallResponse.from(capitalCallService.issueCall(fundId, request));
	}

	@GetMapping("/funds/{fundId}/capital-calls")
	public List<CapitalCallResponse> listCalls(@PathVariable Long fundId) {
		return capitalCallService.listCalls(fundId).stream().map(CapitalCallResponse::from).toList();
	}

	@GetMapping("/funds/summaries")
	public List<FundSummary> listFundSummaries() {
		return capitalCallService.listFundSummaries();
	}

	@GetMapping("/capital-calls/{id}")
	public CapitalCallResponse getCall(@PathVariable Long id) {
		return CapitalCallResponse.from(capitalCallService.getCall(id));
	}

	@PostMapping("/capital-call-items/{itemId}/payments")
	@ResponseStatus(HttpStatus.CREATED)
	public PaymentResponse recordPayment(@PathVariable Long itemId,
			@Valid @RequestBody RecordPaymentRequest request) {
		return PaymentResponse.from(paymentService.recordPayment(itemId, request));
	}

	@GetMapping("/capital-call-items/{itemId}/payments")
	public List<PaymentResponse> listPayments(@PathVariable Long itemId) {
		return paymentService.listPayments(itemId).stream().map(PaymentResponse::from).toList();
	}

	@PostMapping("/payments/{paymentId}/reversal")
	public PaymentResponse reversePayment(@PathVariable Long paymentId,
			@Valid @RequestBody ReversePaymentRequest request) {
		return PaymentResponse.from(paymentService.reversePayment(paymentId, request));
	}

}
