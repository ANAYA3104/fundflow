package com.fundflow.waterfall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class DistributionApiTests {

	private static final String DISTRIBUTIONS = "/api/funds/1/distributions";

	@Autowired
	private ApiClient api;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void createFund() throws Exception {
		api.emptyTables();
		created("/api/funds", """
				{"name": "Alpha Fund I", "vintageYear": 2025}""");
	}

	@Test
	void requiredExampleWithStepByStepBreakdown() throws Exception {
		oneInvestorPaidIn("100000000");

		api.postJson(DISTRIBUTIONS, distribution("d1", "2027-01-01", "150000000"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.totals.returnOfCapital").value(100_000_000.00))
				.andExpect(jsonPath("$.totals.preferredReturn").value(16_640_000.00))
				.andExpect(jsonPath("$.totals.catchUp").value(4_160_000.00))
				.andExpect(jsonPath("$.totals.investorSplit").value(23_360_000.00))
				.andExpect(jsonPath("$.totals.gpSplit").value(5_840_000.00))
				.andExpect(jsonPath("$.totals.investorTotal").value(140_000_000.00))
				.andExpect(jsonPath("$.totals.gpTotal").value(10_000_000.00))
				.andExpect(jsonPath("$.investors[0].steps.length()").value(4))
				.andExpect(jsonPath("$.investors[0].steps[0].remaining").value(50_000_000.00))
				.andExpect(jsonPath("$.investors[0].steps[1].explanation")
						.value("The investor is owed ₹1,66,40,000.00 of 8% yearly preferred return"))
				.andExpect(jsonPath("$.investors[0].steps[2].toGp").value(4_160_000.00))
				.andExpect(jsonPath("$.investors[0].steps[3].remaining").value(0.00));

		api.getJson("/api/distributions/1").andExpect(status().isOk())
				.andExpect(jsonPath("$.totals.gpTotal").value(10_000_000.00))
				.andExpect(jsonPath("$.investors[0].investorName").value("Investor 1"));
	}

	/** Investor 1 paid 600 a year earlier than investor 2 paid 400, so investor 1 is owed more preferred return. */
	@Test
	void eachInvestorHasTheirOwnWaterfall() throws Exception {
		commit("600", "400");
		created("/api/funds/1/capital-calls", call("1000"));
		pay(1, "2025-01-01", "600");
		pay(2, "2026-01-01", "400");

		api.postJson(DISTRIBUTIONS, distribution("d1", "2027-01-01", "1500")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.investors[0].allocated").value(900.00))
				.andExpect(jsonPath("$.investors[0].steps[1].toInvestor").value(99.84))
				.andExpect(jsonPath("$.investors[0].gpTotal").value(60.00))
				.andExpect(jsonPath("$.investors[1].allocated").value(600.00))
				.andExpect(jsonPath("$.investors[1].steps[1].toInvestor").value(32.00))
				.andExpect(jsonPath("$.investors[1].gpTotal").value(40.00));
	}

	@Test
	void roundingRemainderGoesToTheLargestInvestor() throws Exception {
		commit("100", "101", "100");
		created("/api/funds/1/capital-calls", call("301"));
		pay(1, "2025-01-01", "100");
		pay(2, "2025-01-01", "101");
		pay(3, "2025-01-01", "100");

		// Exact shares are 33.2226, 33.5548 and 33.2226. They round to 33.22 + 33.55 + 33.22 = 99.99.
		api.postJson(DISTRIBUTIONS, distribution("d1", "2025-01-01", "100")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.investors[0].allocated").value(33.22))
				.andExpect(jsonPath("$.investors[1].allocated").value(33.56))
				.andExpect(jsonPath("$.investors[2].allocated").value(33.22));
	}

	@Test
	void secondDistributionTakesTheFirstIntoAccount() throws Exception {
		oneInvestorPaidIn("100000000");
		created(DISTRIBUTIONS, distribution("d1", "2026-01-01", "50000000"));

		api.postJson(DISTRIBUTIONS, distribution("d2", "2027-01-01", "100000000")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.totals.returnOfCapital").value(50_000_000.00))
				.andExpect(jsonPath("$.totals.preferredReturn").value(12_640_000.00))
				.andExpect(jsonPath("$.totals.catchUp").value(3_160_000.00))
				.andExpect(jsonPath("$.totals.investorSplit").value(27_360_000.00))
				.andExpect(jsonPath("$.totals.gpSplit").value(6_840_000.00));
		api.getJson(DISTRIBUTIONS).andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void reversedAndLaterPaymentsDoNotCount() throws Exception {
		commit("1000");
		created("/api/funds/1/capital-calls", call("1000"));
		pay(1, "2025-01-01", "100");
		pay(1, "2025-01-01", "200");
		pay(1, "2028-01-01", "300");
		api.postJson("/api/payments/2/reversal", """
				{"reversalDate": "2025-01-02"}""").andExpect(status().isOk());

		api.postJson(DISTRIBUTIONS + "/preview", preview("2027-01-01", "50")).andExpect(status().isOk())
				.andExpect(jsonPath("$.investors[0].steps[0].explanation")
						.value("The investor is owed ₹100.00 of contributed capital"));
	}

	@Test
	void postsBalancedLedgerEntries() throws Exception {
		oneInvestorPaidIn("100000000");
		created(DISTRIBUTIONS, distribution("d1", "2027-01-01", "150000000"));

		expectBalance("CASH", 100_000_000.00);
		expectBalance("INVESTMENT_PROCEEDS", -150_000_000.00);
		expectBalance("DISTRIBUTIONS_TO_INVESTORS", 140_000_000.00);
		expectBalance("DISTRIBUTIONS_TO_GP", 10_000_000.00);
		assertThat(jdbc.queryForObject("SELECT SUM(debit) - SUM(credit) FROM journal_line", BigDecimal.class))
				.isEqualByComparingTo("0");
	}

	@Test
	void previewCalculatesButSavesNothing() throws Exception {
		oneInvestorPaidIn("100000000");
		int entriesBefore = count("journal_entry");

		api.postJson(DISTRIBUTIONS + "/preview", preview("2027-01-01", "150000000")).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isEmpty())
				.andExpect(jsonPath("$.totals.gpTotal").value(10_000_000.00));

		assertThat(count("distribution")).isZero();
		assertThat(count("journal_entry")).isEqualTo(entriesBefore);
	}

	@Test
	void repeatedAndSimultaneousRequestsAreSavedOnce() throws Exception {
		oneInvestorPaidIn("1000");
		String request = distribution("d1", "2027-01-01", "500");

		assertThat(api.postTogether(DISTRIBUTIONS, List.of(request, request, request))).containsOnly(201);
		api.postJson(DISTRIBUTIONS, request).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.investors[0].investorName").value("Investor 1"));
		api.postJson(DISTRIBUTIONS, distribution("d1", "2027-01-01", "501")).andExpect(status().isConflict());

		assertThat(count("distribution")).isEqualTo(1);
	}

	@Test
	void simultaneousDistributionsSeeEachOther() throws Exception {
		oneInvestorPaidIn("1000");

		assertThat(api.postTogether(DISTRIBUTIONS, List.of(distribution("d1", "2025-01-01", "700"),
				distribution("d2", "2025-01-01", "700")))).containsOnly(201);

		// Without the lock, both would return 700 of capital: 1,400 in total
		assertThat(jdbc.queryForObject("SELECT SUM(return_of_capital) FROM distribution_item", BigDecimal.class))
				.isEqualByComparingTo("1000");
	}

	@Test
	void historyUsedByADistributionCannotChange() throws Exception {
		commit("1000");
		created("/api/funds/1/capital-calls", call("1000"));
		pay(1, "2025-01-01", "400");
		created(DISTRIBUTIONS, distribution("d1", "2027-01-01", "100"));

		api.postJson("/api/capital-call-items/1/payments", payment("2027-01-01", "10")).andExpect(status().isConflict());
		api.postJson("/api/payments/1/reversal", """
				{"reversalDate": "2027-02-01"}""").andExpect(status().isConflict());
		api.postJson(DISTRIBUTIONS, distribution("d2", "2026-12-31", "100")).andExpect(status().isConflict());

		pay(1, "2027-01-02", "10");
	}

	@Test
	void rejectsInvalidRequests() throws Exception {
		api.postJson(DISTRIBUTIONS, "{}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.idempotencyKey").exists())
				.andExpect(jsonPath("$.errors.distributionDate").exists())
				.andExpect(jsonPath("$.errors.amount").exists());
		api.postJson(DISTRIBUTIONS, distribution("d1", "2027-01-01", "100"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("No capital was paid in by 2027-01-01"));
		api.postJson("/api/funds/99/distributions", distribution("d1", "2027-01-01", "1"))
				.andExpect(status().isNotFound());
		api.getJson("/api/distributions/99").andExpect(status().isNotFound());
	}

	private void oneInvestorPaidIn(String amount) throws Exception {
		commit(amount);
		created("/api/funds/1/capital-calls", call(amount));
		pay(1, "2025-01-01", amount);
	}

	/** Creates investors 1, 2, 3... with these commitments. */
	private void commit(String... amounts) throws Exception {
		for (int i = 1; i <= amounts.length; i++) {
			created("/api/investors", """
					{"name": "Investor %d", "email": "investor%d@fund.example"}""".formatted(i, i));
			created("/api/funds/1/commitments", """
					{"investorId": %d, "amount": %s}""".formatted(i, amounts[i - 1]));
		}
	}

	private void pay(int itemId, String date, String amount) throws Exception {
		created("/api/capital-call-items/" + itemId + "/payments", payment(date, amount));
	}

	private void created(String url, String json) throws Exception {
		api.postJson(url, json).andExpect(status().isCreated());
	}

	private String call(String amount) {
		return """
				{"idempotencyKey": "c1", "callDate": "2025-01-01", "dueDate": "2025-01-15", "amount": %s}"""
				.formatted(amount);
	}

	private String payment(String date, String amount) {
		return """
				{"idempotencyKey": "%s", "paymentDate": "%s", "amount": %s}"""
				.formatted(UUID.randomUUID(), date, amount);
	}

	private String distribution(String key, String date, String amount) {
		return """
				{"idempotencyKey": "%s", "distributionDate": "%s", "amount": %s}""".formatted(key, date, amount);
	}

	private String preview(String date, String amount) {
		return """
				{"distributionDate": "%s", "amount": %s}""".formatted(date, amount);
	}

	private void expectBalance(String account, double balance) throws Exception {
		api.getJson("/api/funds/1/trial-balance")
				.andExpect(jsonPath("$[?(@.account == '" + account + "')].balance").value(balance));
	}

	private int count(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}

}
