package com.fundflow.closing;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/** One investor has promised 1,000 and owes 600 on capital call 1. */
@IntegrationTest
class FundClosingApiTests {

	private static final String CSV = "bank_txn_id,date,amount,reference,payer_name\nT1,2025-01-10,50,NOBODY,Someone\n";

	@Autowired
	private ApiClient api;

	@BeforeEach
	void createCapitalCall() throws Exception {
		api.emptyTables();
		created("/api/funds", """
				{"name": "Alpha Fund I", "vintageYear": 2025}""");
		created("/api/investors", """
				{"name": "Maple Pension", "email": "ops@maple.example"}""");
		created("/api/funds/1/commitments", """
				{"investorId": 1, "amount": 1000}""");
		created("/api/funds/1/capital-calls", call("c1"));
	}

	@Test
	void aClosedFundKeepsItsRecordsButNothingCanChange() throws Exception {
		pay();
		created("/api/funds/1/distributions", distribution("d1"));

		close("2025-06-30").andExpect(status().isNoContent());

		api.getJson("/api/funds/1").andExpect(jsonPath("$.endedOn").value("2025-06-30"));
		api.getJson("/api/funds/summaries").andExpect(jsonPath("$[0].endedOn").value("2025-06-30"));
		api.getJson("/api/funds/1/capital-calls").andExpect(jsonPath("$.length()").value(1));
		api.getJson("/api/funds/1/distributions").andExpect(jsonPath("$.length()").value(1));

		readOnly(api.postJson("/api/funds/1/capital-calls", call("c2")));
		readOnly(api.postJson("/api/funds/1/distributions", distribution("d2")));
		readOnly(api.postJson("/api/payments/1/reversal", """
				{"reversalDate": "2025-07-01"}"""));
		readOnly(api.uploadCsv("/api/funds/1/bank-statements", CSV));
		readOnly(api.deleteJson("/api/funds/1"));
		readOnly(close("2025-07-01"));
	}

	@Test
	void waitsUntilInvestorsHavePaid() throws Exception {
		refused(close("2025-06-30"), "Investors still owe ₹600.00 on capital calls");
	}

	@Test
	void waitsUntilEveryBankTransferIsResolved() throws Exception {
		pay();
		api.uploadCsv("/api/funds/1/bank-statements", CSV).andExpect(status().isCreated());
		refused(close("2025-06-30"), "A bank transfer is still waiting for a decision");

		api.postJson("/api/bank-transactions/1/dismiss", """
				{"reason": "Sent back"}""").andExpect(status().isOk());
		close("2025-06-30").andExpect(status().isNoContent());
		readOnly(api.postJson("/api/bank-transactions/1/dismiss", """
				{"reason": "Again"}"""));
	}

	@Test
	void cannotCloseBeforeTheLastDistribution() throws Exception {
		pay();
		created("/api/funds/1/distributions", distribution("d1"));
		refused(close("2025-05-31"), "The closing date cannot be before the last distribution on 2025-06-01");
		close("2025-06-01").andExpect(status().isNoContent());
	}

	@Test
	void aFundWithoutCallsIsDeletedInsteadOfClosed() throws Exception {
		created("/api/funds", """
				{"name": "New Fund", "vintageYear": 2026}""");
		refused(api.postJson("/api/funds/2/closing", """
				{"closingDate": "2025-06-30"}"""), "New Fund has never called capital, so delete it instead of closing it");
	}

	private void pay() throws Exception {
		created("/api/capital-call-items/1/payments", """
				{"idempotencyKey": "p1", "paymentDate": "2025-01-10", "amount": 600}""");
	}

	private ResultActions close(String date) throws Exception {
		return api.postJson("/api/funds/1/closing", "{\"closingDate\": \"" + date + "\"}");
	}

	private void readOnly(ResultActions result) throws Exception {
		refused(result, "Alpha Fund I was closed on 2025-06-30 and can only be read");
	}

	private void refused(ResultActions result, String reason) throws Exception {
		result.andExpect(status().isConflict()).andExpect(jsonPath("$.detail").value(reason));
	}

	private void created(String url, String json) throws Exception {
		api.postJson(url, json).andExpect(status().isCreated());
	}

	private String call(String key) {
		return """
				{"idempotencyKey": "%s", "callDate": "2025-01-01", "dueDate": "2025-01-15", "amount": 600}""".formatted(key);
	}

	private String distribution(String key) {
		return """
				{"idempotencyKey": "%s", "distributionDate": "2025-06-01", "amount": 700}""".formatted(key);
	}

}
