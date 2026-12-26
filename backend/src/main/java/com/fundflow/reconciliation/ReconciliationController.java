package com.fundflow.reconciliation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.fundflow.common.BadRequestException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class ReconciliationController {

	private static final int MAX_FILE_NAME_LENGTH = 255;

	private final ReconciliationService reconciliationService;

	public ReconciliationController(ReconciliationService reconciliationService) {
		this.reconciliationService = reconciliationService;
	}

	@PostMapping(path = "/funds/{fundId}/bank-statements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public BankStatementResponse upload(@PathVariable Long fundId, @RequestParam("file") MultipartFile file)
			throws IOException {
		String fileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
		if (fileName.length() > MAX_FILE_NAME_LENGTH) {
			throw new BadRequestException("The file name is too long");
		}
		String csv = new String(file.getBytes(), StandardCharsets.UTF_8);
		return BankStatementResponse.from(reconciliationService.importStatement(fundId, fileName, csv));
	}

	@GetMapping("/funds/{fundId}/bank-statements")
	public List<BankStatementResponse> listStatements(@PathVariable Long fundId) {
		return reconciliationService.listStatements(fundId).stream().map(BankStatementResponse::from).toList();
	}

	@GetMapping("/funds/{fundId}/bank-transactions/needs-review")
	public List<BankTransactionResponse> listNeedsReview(@PathVariable Long fundId) {
		return reconciliationService.listNeedsReview(fundId).stream().map(BankTransactionResponse::from).toList();
	}

	@PostMapping("/bank-transactions/{id}/apply")
	public BankTransactionResponse apply(@PathVariable Long id, @Valid @RequestBody ApplyTransactionRequest request) {
		return BankTransactionResponse.from(reconciliationService.apply(id, request));
	}

	@PostMapping("/bank-transactions/{id}/dismiss")
	public BankTransactionResponse dismiss(@PathVariable Long id,
			@Valid @RequestBody DismissTransactionRequest request) {
		return BankTransactionResponse.from(reconciliationService.dismiss(id, request));
	}

}
