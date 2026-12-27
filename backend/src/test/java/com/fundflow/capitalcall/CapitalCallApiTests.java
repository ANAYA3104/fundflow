package com.fundflow.capitalcall;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Fund 1 has two investors: Maple committed 6,000 and Oak committed 4,000. */
@IntegrationTest
class CapitalCallApiTests {

	private static final String CALLS = "/api/funds/1/capital-calls";

	private static final String MAPLE_PAYMENTS = "/api/capital-call-items/1/payments";

	@Autowired
	private ApiClient api;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void createFundWithTwoInvestors() throws Exception {
		api.emptyTables();
		created("/api/funds", """
				{"name": "Alpha Fund I", "vintageYear": 2025}""");
		created("/api/investors", """
				{"name": "Maple Pension", "email": "ops@maple.example"}""");
		created("/api/investors", """
				{"name": "Oak Endowment", "email": "ops@oak.example"}""");
		created("/api/funds/1/commitments", """
				{"investorId": 1, "amount": 6000}""");
		created("/api/funds/1/commitments", """
				{"investorId": 2, "amount": 4000}""");
	}

	@Test
	void issuesACallSplitByCommitment() throws Exception {
		api.postJson(CALLS, call("c1", "1000"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("ISSUED"))
				.andExpect(jsonPath("$.items[0].amount").value(600.00))
				.andExpect(jsonPath("$.items[0].reference").value("CALL1-INV1"))
				.andExpect(jsonPath("$.items[1].amount").value(400.00));

		api.getJson(CALLS).andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].items[1].investorName").value("Oak Endowment"));
	}

	@Test
	void statusFollowsThePayments() throws Exception {
		created(CALLS, call("c1", "1000"));

		created(MAPLE_PAYMENTS, payment("p1", "200"));
		expectStatuses("PARTIALLY_PAID", "PARTIALLY_PAID", "ISSUED");

		created(MAPLE_PAYMENTS, payment("p2", "400"));
		expectStatuses("PARTIALLY_PAID", "PAID", "ISSUED");

		created("/api/capital-call-items/2/payments", payment("p3", "400"));
		expectStatuses("PAID", "PAID", "PAID");
	}

	@Test
	void callCannotExceedTheUnfundedCommitment() throws Exception {
		created(CALLS, call("c1", "7000"));

		api.postJson(CALLS, call("c2", "3000.01"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("The call exceeds the unfunded commitment of ₹3,000.00"));
		created(CALLS, call("c3", "3000"));
	}

	@Test
	void rejectsInvalidRequests() throws Exception {
		api.postJson(CALLS, "{}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.idempotencyKey").exists())
				.andExpect(jsonPath("$.errors.callDate").exists())
				.andExpect(jsonPath("$.errors.dueDate").exists())
				.andExpect(jsonPath("$.errors.amount").exists());
		api.postJson(CALLS, call("c1", "1000").replace("2025-01-15", "2024-12-31"))
				.andExpect(status().isBadRequest());
		api.postJson("/api/funds/99/capital-calls", call("c1", "1000")).andExpect(status().isNotFound());
		api.getJson("/api/capital-calls/99").andExpect(status().isNotFound());
		api.postJson("/api/capital-call-items/99/payments", payment("p1", "1")).andExpect(status().isNotFound());
		api.getJson("/api/capital-call-items/99/payments").andExpect(status().isNotFound());
		api.postJson("/api/payments/99/reversal", reversal("2025-01-11")).andExpect(status().isNotFound());
	}

	@Test
	void fundIsClosedToNewCommitmentsAfterTheFirstCall() throws Exception {
		created(CALLS, call("c1", "1000"));
		created("/api/investors", """
				{"name": "Late Investor", "email": "ops@late.example"}""");

		api.postJson("/api/funds/1/commitments", """
				{"investorId": 3, "amount": 100}""").andExpect(status().isConflict());
		api.getJson("/api/funds/1").andExpect(jsonPath("$.closed").value(true));
	}

	@Test
	void paymentCannotExceedWhatIsOutstanding() throws Exception {
		created(CALLS, call("c1", "1000"));

		api.postJson(MAPLE_PAYMENTS, payment("p1", "600.01"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("The payment exceeds the outstanding amount of ₹600.00"));
	}

	@Test
	void everyEventPostsABalancedEntry() throws Exception {
		created(CALLS, call("c1", "1000"));
		created(MAPLE_PAYMENTS, payment("p1", "250"));

		api.getJson("/api/funds/1/journal-entries").andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].lines.length()").value(4))
				.andExpect(jsonPath("$[1].lines[0].account").value("CASH"))
				.andExpect(jsonPath("$[1].lines[0].debit").value(250.00));
		expectBalance("CASH", "250.00");
		expectBalance("CAPITAL_CALLS_RECEIVABLE", "750.00");
		expectBalance("CONTRIBUTED_CAPITAL", "-1000.00");
		expectLedgerToBalance();
	}

	@Test
	void reversalUndoesAPaymentButKeepsTheHistory() throws Exception {
		created(CALLS, call("c1", "1000"));
		created(MAPLE_PAYMENTS, payment("p1", "600"));

		api.postJson("/api/payments/1/reversal", reversal("2025-01-09")).andExpect(status().isBadRequest());
		api.postJson("/api/payments/1/reversal", reversal("2025-01-11"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.reversedOn").value("2025-01-11"));
		api.postJson("/api/payments/1/reversal", reversal("2025-01-11")).andExpect(status().isConflict());

		expectStatuses("ISSUED", "ISSUED", "ISSUED");
		expectBalance("CASH", "0.00");
		expectBalance("CAPITAL_CALLS_RECEIVABLE", "1000.00");
		expectLedgerToBalance();
		api.getJson("/api/funds/1/journal-entries")
				.andExpect(jsonPath("$.length()").value(3))
				.andExpect(jsonPath("$[2].reversalOfId").value(2));
		api.getJson(MAPLE_PAYMENTS).andExpect(jsonPath("$.length()").value(1));
		created(MAPLE_PAYMENTS, payment("p2", "600"));
	}

	@Test
	void repeatingARequestWithTheSameKeyChangesNothing() throws Exception {
		created(CALLS, call("c1", "1000"));
		api.postJson(CALLS, call("c1", "1000")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.items[0].investorName").value("Maple Pension"));
		created(MAPLE_PAYMENTS, payment("p1", "200"));
		api.postJson(MAPLE_PAYMENTS, payment("p1", "200")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(1));

		assertThat(count("capital_call")).isEqualTo(1);
		assertThat(count("payment")).isEqualTo(1);
		assertThat(count("journal_entry")).isEqualTo(2);
	}

	@Test
	void sameKeyWithDifferentDetailsIsRejected() throws Exception {
		created(CALLS, call("c1", "1000"));
		api.postJson(CALLS, call("c1", "2000")).andExpect(status().isConflict());

		created(MAPLE_PAYMENTS, payment("p1", "200"));
		api.postJson(MAPLE_PAYMENTS, payment("p1", "300")).andExpect(status().isConflict());
	}

	@Test
	void simultaneousCallsCannotExceedTheCommitment() throws Exception {
		List<Integer> statuses = api.postTogether(CALLS, List.of(call("c1", "6000"), call("c2", "6000")));

		assertThat(statuses).containsExactlyInAnyOrder(201, 409);
		assertThat(count("capital_call")).isEqualTo(1);
		expectLedgerToBalance();
	}

	@Test
	void simultaneousPaymentsCannotOverpay() throws Exception {
		created(CALLS, call("c1", "1000"));

		List<Integer> statuses = api.postTogether(MAPLE_PAYMENTS,
				List.of(payment("p1", "200"), payment("p2", "200"), payment("p3", "200"), payment("p4", "200")));

		assertThat(statuses).containsExactlyInAnyOrder(201, 201, 201, 409);
		expectBalance("CASH", "600.00");
		expectLedgerToBalance();
	}

	@Test
	void simultaneousRepeatsOfOneRequestAreSavedOnce() throws Exception {
		String call = call("c1", "1000");
		assertThat(api.postTogether(CALLS, List.of(call, call, call))).containsOnly(201);

		String payment = payment("p1", "200");
		assertThat(api.postTogether(MAPLE_PAYMENTS, List.of(payment, payment, payment))).containsOnly(201);

		assertThat(count("capital_call")).isEqualTo(1);
		assertThat(count("payment")).isEqualTo(1);
		expectBalance("CASH", "200.00");
	}

	private void created(String url, String json) throws Exception {
		api.postJson(url, json).andExpect(status().isCreated());
	}

	private String call(String key, String amount) {
		return """
				{"idempotencyKey": "%s", "callDate": "2025-01-01", "dueDate": "2025-01-15", "amount": %s}"""
				.formatted(key, amount);
	}

	private String payment(String key, String amount) {
		return """
				{"idempotencyKey": "%s", "paymentDate": "2025-01-10", "amount": %s}""".formatted(key, amount);
	}

	private String reversal(String date) {
		return """
				{"reversalDate": "%s"}""".formatted(date);
	}

	private void expectStatuses(String call, String maple, String oak) throws Exception {
		api.getJson("/api/capital-calls/1")
				.andExpect(jsonPath("$.status").value(call))
				.andExpect(jsonPath("$.items[0].status").value(maple))
				.andExpect(jsonPath("$.items[1].status").value(oak));
	}

	private void expectBalance(String account, String balance) throws Exception {
		api.getJson("/api/funds/1/trial-balance")
				.andExpect(jsonPath("$[?(@.account == '" + account + "')].balance")
						.value(Double.valueOf(balance)));
	}

	private void expectLedgerToBalance() {
		assertThat(jdbc.queryForObject("SELECT SUM(debit) - SUM(credit) FROM journal_line", BigDecimal.class))
				.isEqualByComparingTo("0");
	}

	private int count(String table) {
		return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
	}

}
