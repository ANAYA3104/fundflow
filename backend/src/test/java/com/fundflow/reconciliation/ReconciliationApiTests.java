package com.fundflow.reconciliation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Investors 1, 2 and 3 owe 5 crore, 3 crore and 2 crore on capital call 1. */
@IntegrationTest
class ReconciliationApiTests {

	private static final String STATEMENTS = "/api/funds/1/bank-statements";

	private static final String NEEDS_REVIEW = "/api/funds/1/bank-transactions/needs-review";

	@Autowired
	private ApiClient api;

	@Autowired
	private JdbcTemplate jdbc;

	private String sampleFile;

	@BeforeEach
	void createCapitalCall() throws Exception {
		sampleFile = Files.readString(Path.of("../sample-data/bank-statement.csv"));
		api.emptyTables();
		created("/api/funds", """
				{"name": "Alpha Fund I", "vintageYear": 2025}""");
		int[] commitments = { 500_000_000, 300_000_000, 200_000_000 };
		for (int i = 1; i <= 3; i++) {
			created("/api/investors", """
					{"name": "Investor %d", "email": "investor%d@fund.example"}""".formatted(i, i));
			created("/api/funds/1/commitments", """
					{"investorId": %d, "amount": %d}""".formatted(i, commitments[i - 1]));
		}
		created("/api/funds/1/capital-calls", """
				{"idempotencyKey": "c1", "callDate": "2025-01-01", "dueDate": "2025-01-15", "amount": 100000000}""");
	}

	@Test
	void sampleFileShowsAllFiveResults() throws Exception {
		api.uploadCsv(STATEMENTS, sampleFile).andExpect(status().isCreated())
				.andExpect(jsonPath("$.summary.MATCHED").value(1))
				.andExpect(jsonPath("$.summary.SHORT").value(1))
				.andExpect(jsonPath("$.summary.EXCESS").value(1))
				.andExpect(jsonPath("$.summary.UNKNOWN").value(1))
				.andExpect(jsonPath("$.summary.DUPLICATE").value(1))
				.andExpect(jsonPath("$.transactions[0].result").value("MATCHED"))
				.andExpect(jsonPath("$.transactions[0].status").value("POSTED"))
				.andExpect(jsonPath("$.transactions[1].result").value("SHORT"))
				.andExpect(jsonPath("$.transactions[1].note").value("₹2,00,00,000.00 is still outstanding"))
				.andExpect(jsonPath("$.transactions[2].result").value("EXCESS"))
				.andExpect(jsonPath("$.transactions[2].status").value("NEEDS_REVIEW"))
				.andExpect(jsonPath("$.transactions[3].result").value("UNKNOWN"))
				.andExpect(jsonPath("$.transactions[3].payerName").value("Konkan Traders, Mumbai"))
				.andExpect(jsonPath("$.transactions[4].result").value("DUPLICATE"))
				.andExpect(jsonPath("$.transactions[4].status").value("DISMISSED"));

		// Only MATCHED and SHORT are recorded
		expectCash("60000000");
		api.getJson("/api/capital-calls/1")
				.andExpect(jsonPath("$.items[0].status").value("PAID"))
				.andExpect(jsonPath("$.items[1].status").value("PARTIALLY_PAID"))
				.andExpect(jsonPath("$.items[2].status").value("ISSUED"));
		api.getJson(NEEDS_REVIEW).andExpect(jsonPath("$.length()").value(2));
		api.getJson(STATEMENTS).andExpect(jsonPath("$[0].transactions.length()").value(5));
	}

	@Test
	void uploadingTheSameFileAgainPostsNothing() throws Exception {
		api.uploadCsv(STATEMENTS, sampleFile).andExpect(status().isCreated());

		api.uploadCsv(STATEMENTS, sampleFile).andExpect(status().isCreated())
				.andExpect(jsonPath("$.summary.DUPLICATE").value(5));

		expectCash("60000000");
		assertThat(count("payment")).isEqualTo(2);
		api.getJson(NEEDS_REVIEW).andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void uploadingTheSameFileAtTheSameMomentPostsOnce() throws Exception {
		Callable<Integer> upload = () -> api.uploadCsv(STATEMENTS, sampleFile).andReturn().getResponse().getStatus();

		assertThat(api.runTogether(List.of(upload, upload, upload))).containsOnly(201);

		expectCash("60000000");
		assertThat(count("payment")).isEqualTo(2);
	}

	@Test
	void twoTransfersCanPayOneInvestorsShare() throws Exception {
		upload("T1,2025-01-10,10000000,CALL1-INV2,Oak", "T2,2025-01-11,20000000,CALL1-INV2,Oak",
				"T3,2025-01-12,1,CALL1-INV2,Oak")
				.andExpect(jsonPath("$.transactions[0].result").value("SHORT"))
				.andExpect(jsonPath("$.transactions[1].result").value("MATCHED"))
				.andExpect(jsonPath("$.transactions[2].result").value("EXCESS"));
	}

	@Test
	void sameBankIdWithDifferentDetailsIsFlagged() throws Exception {
		upload("T1,2025-01-10,10000000,CALL1-INV2,Oak", "T1,2025-01-10,20000000,CALL1-INV2,Oak")
				.andExpect(jsonPath("$.transactions[1].result").value("DUPLICATE"))
				.andExpect(jsonPath("$.transactions[1].note")
						.value("Already imported with different details. Check this with the bank."));
		expectCash("10000000");
	}

	@Test
	void excessIsResolvedByApplyingWhatIsOwed() throws Exception {
		upload("T1,2025-01-10,25000000,CALL1-INV3,Cedar");

		api.postJson("/api/bank-transactions/1/apply", apply(3, "25000000")).andExpect(status().isConflict());
		api.postJson("/api/bank-transactions/1/apply", apply(3, "20000000")).andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("POSTED"))
				.andExpect(jsonPath("$.note").value("Applied ₹2,00,00,000.00 to CALL1-INV3. Return ₹50,00,000.00 to the payer."));

		expectCash("20000000");
		api.postJson("/api/bank-transactions/1/apply", apply(3, "1")).andExpect(status().isConflict());
		api.getJson(NEEDS_REVIEW).andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void unknownIsResolvedByApplyingOrDismissing() throws Exception {
		upload("T1,2025-01-10,30000000,typo,Oak", "T2,2025-01-10,7500000,INVOICE 778,Birch");

		api.postJson("/api/bank-transactions/1/apply", apply(2, "30000000.01")).andExpect(status().isConflict());
		api.postJson("/api/bank-transactions/1/apply", apply(99, "30000000")).andExpect(status().isNotFound());
		api.postJson("/api/bank-transactions/1/apply", apply(2, "30000000")).andExpect(status().isOk());
		api.postJson("/api/bank-transactions/2/dismiss", "{\"reason\": \" \"}").andExpect(status().isBadRequest());
		api.postJson("/api/bank-transactions/2/dismiss", "{\"reason\": \"Sent back\"}").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("DISMISSED"))
				.andExpect(jsonPath("$.note").value("Sent back"));
		api.postJson("/api/bank-transactions/2/dismiss", "{\"reason\": \"Again\"}").andExpect(status().isConflict());
		api.postJson("/api/bank-transactions/99/dismiss", "{\"reason\": \"x\"}").andExpect(status().isNotFound());

		expectCash("30000000");
	}

	@Test
	void simultaneousResolutionsPostOnce() throws Exception {
		upload("T1,2025-01-10,30000000,typo,Oak");

		assertThat(api.postTogether("/api/bank-transactions/1/apply", List.of(apply(2, "10000000"), apply(1, "10000000"))))
				.containsExactlyInAnyOrder(200, 409);
		expectCash("10000000");
	}

	@Test
	void referencesOfAnotherFundAreUnknown() throws Exception {
		created("/api/funds", """
				{"name": "Beta Fund", "vintageYear": 2025}""");

		api.uploadCsv("/api/funds/2/bank-statements", sampleFile).andExpect(status().isCreated())
				.andExpect(jsonPath("$.summary.UNKNOWN").value(4))
				.andExpect(jsonPath("$.summary.DUPLICATE").value(1));
		api.postJson("/api/bank-transactions/1/apply", apply(1, "1")).andExpect(status().isNotFound());
		expectCash("0");
	}

	@Test
	void paymentDatedBeforeADistributionNeedsReview() throws Exception {
		upload("T1,2025-01-10,50000000,CALL1-INV1,Maple");
		created("/api/funds/1/distributions", """
				{"idempotencyKey": "d1", "distributionDate": "2025-06-30", "amount": 1000}""");

		upload("T2,2025-06-30,30000000,CALL1-INV2,Oak")
				.andExpect(jsonPath("$.transactions[0].result").value("MATCHED"))
				.andExpect(jsonPath("$.transactions[0].status").value("NEEDS_REVIEW"));
		api.postJson("/api/bank-transactions/2/apply", apply(2, "30000000")).andExpect(status().isConflict());
		api.postJson("/api/bank-transactions/2/apply", """
				{"itemId": 2, "amount": 30000000, "paymentDate": "2025-07-01"}""").andExpect(status().isOk());
	}

	@Test
	void oneBadRowRejectsTheWholeFile() throws Exception {
		api.uploadCsv(STATEMENTS, sampleFile + "TXN-1005,yesterday,5,CALL1-INV1,Maple\n")
				.andExpect(status().isBadRequest());
		assertThat(count("bank_statement")).isZero();
		assertThat(count("payment")).isZero();

		api.uploadCsv("/api/funds/99/bank-statements", sampleFile).andExpect(status().isNotFound());
	}

	private ResultActions upload(String... rows) throws Exception {
		return api.uploadCsv(STATEMENTS, "bank_txn_id,date,amount,reference,payer_name\n" + String.join("\n", rows))
				.andExpect(status().isCreated());
	}

	private void created(String url, String json) throws Exception {
		api.postJson(url, json).andExpect(status().isCreated());
	}

	private String apply(int itemId, String amount) {
		return """
				{"itemId": %d, "amount": %s}""".formatted(itemId, amount);
	}

	private void expectCash(String amount) {
		assertThat(jdbc.queryForObject("SELECT COALESCE(SUM(debit), 0) FROM journal_line "
				+ "JOIN journal_entry e ON e.id = journal_entry_id WHERE account = 'CASH' AND description LIKE 'Payment%'",
				BigDecimal.class)).isEqualByComparingTo(amount);
	}

	private int count(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}

}
