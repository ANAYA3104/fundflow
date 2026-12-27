package com.fundflow.fund;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Calls the fund, investor and commitment APIs the way a real client would. */
@IntegrationTest
class FundApiTests {

	private static final String FUND = """
			{"name": "Alpha Fund I", "vintageYear": 2025}""";

	private static final String INVESTOR = """
			{"name": "Maple Pension", "email": "ops@maple.example"}""";

	@Autowired
	private ApiClient api;

	@Autowired
	private JdbcTemplate jdbc;

	/** Every test starts with empty tables, and ids start again from 1. */
	@BeforeEach
	void emptyTables() {
		api.emptyTables();
	}

	@Test
	void createsAndReadsAFund() throws Exception {
		postJson("/api/funds", FUND).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));

		api.getJson("/api/funds/1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Alpha Fund I"))
				.andExpect(jsonPath("$.vintageYear").value(2025));
		api.getJson("/api/funds").andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void createsAndReadsAnInvestor() throws Exception {
		postJson("/api/investors", INVESTOR).andExpect(status().isCreated());

		api.getJson("/api/investors/1")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ops@maple.example"));
		api.getJson("/api/investors").andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void createsAndListsACommitmentWithTwoDecimals() throws Exception {
		createFundAndInvestor();

		postJson("/api/funds/1/commitments", commitment("5000000"))
				.andExpect(status().isCreated())
				.andExpect(content().string(Matchers.containsString("\"amount\":5000000.00")));

		api.getJson("/api/funds/1/commitments")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].investorName").value("Maple Pension"))
				.andExpect(content().string(Matchers.containsString("\"amount\":5000000.00")));
	}

	@Test
	void rejectsInvalidFundAndNamesEachBadField() throws Exception {
		postJson("/api/funds", """
				{"name": " ", "vintageYear": 1800}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.vintageYear").exists());
	}

	@Test
	void rejectsInvalidEmail() throws Exception {
		postJson("/api/investors", """
				{"name": "Maple Pension", "email": "not-an-email"}""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").exists());
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "-100", "100.123", "null", "123456789012345678" })
	void rejectsInvalidCommitmentAmounts(String amount) throws Exception {
		createFundAndInvestor();

		postJson("/api/funds/1/commitments", commitment(amount))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.amount").exists());
	}

	@Test
	void rejectsUnreadableJson() throws Exception {
		postJson("/api/funds", "{not json").andExpect(status().isBadRequest());
	}

	@Test
	void returnsNotFoundForUnknownRecords() throws Exception {
		api.getJson("/api/funds/99")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Fund 99 not found"));
		api.getJson("/api/investors/99").andExpect(status().isNotFound());
		api.getJson("/api/funds/99/commitments").andExpect(status().isNotFound());

		postJson("/api/funds", FUND);
		postJson("/api/funds/1/commitments", commitment("100"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Investor 1 not found"));
	}

	@Test
	void rejectsDuplicatesIgnoringUpperAndLowerCase() throws Exception {
		createFundAndInvestor();
		postJson("/api/funds/1/commitments", commitment("100")).andExpect(status().isCreated());

		postJson("/api/funds", FUND.replace("Alpha", "ALPHA")).andExpect(status().isConflict());
		postJson("/api/investors", INVESTOR.replace("ops@", "OPS@")).andExpect(status().isConflict());
		postJson("/api/funds/1/commitments", commitment("200")).andExpect(status().isConflict());
	}

	@Test
	void onlyOneOfTwoSimultaneousCommitmentsIsSaved() throws Exception {
		createFundAndInvestor();
		Callable<Integer> request = () -> postJson("/api/funds/1/commitments", commitment("100"))
				.andReturn().getResponse().getStatus();

		List<Integer> statuses;
		try (var threads = Executors.newFixedThreadPool(2)) {
			var results = threads.invokeAll(List.of(request, request));
			statuses = List.of(results.get(0).get(), results.get(1).get());
		}

		assertThat(statuses).containsExactlyInAnyOrder(201, 409);
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM commitment", Integer.class)).isEqualTo(1);
	}

	@Test
	void databaseItselfRejectsANegativeCommitment() throws Exception {
		createFundAndInvestor();

		assertThatThrownBy(() -> jdbc.update("INSERT INTO commitment (fund_id, investor_id, amount) VALUES (1, 1, -5)"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void deletesAFundWithItsCommitmentsAndThenTheInvestor() throws Exception {
		createFundAndInvestor();
		postJson("/api/funds/1/commitments", commitment("5000000")).andExpect(status().isCreated());

		api.deleteJson("/api/investors/1")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Maple Pension has a commitment to Alpha Fund I, so it must be kept"));
		api.deleteJson("/api/funds/1").andExpect(status().isNoContent());
		api.deleteJson("/api/investors/1").andExpect(status().isNoContent());

		api.getJson("/api/funds").andExpect(jsonPath("$.length()").value(0));
		api.getJson("/api/investors").andExpect(jsonPath("$.length()").value(0));
		assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM commitment", Integer.class)).isZero();
	}

	@Test
	void keepsAFundThatHasCalledCapital() throws Exception {
		createFundAndInvestor();
		postJson("/api/funds/1/commitments", commitment("5000000")).andExpect(status().isCreated());
		postJson("/api/funds/1/capital-calls", """
				{"callDate": "2025-01-01", "dueDate": "2025-01-15", "amount": 1000, "idempotencyKey": "call-1"}""")
				.andExpect(status().isCreated());

		api.deleteJson("/api/funds/1")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Alpha Fund I has already called capital, so its records must be kept"));
		api.getJson("/api/funds/1/commitments").andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void keepsAFundThatHasABankStatement() throws Exception {
		createFundAndInvestor();
		postJson("/api/funds/1/commitments", commitment("5000000")).andExpect(status().isCreated());
		jdbc.update("INSERT INTO bank_statement (fund_id, file_name, uploaded_at) VALUES (1, 'bank.csv', now())");

		api.deleteJson("/api/funds/1")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Alpha Fund I has an uploaded bank statement, so its records must be kept"));
		api.getJson("/api/funds/1/commitments").andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void deletingSomethingUnknownIsNotFound() throws Exception {
		api.deleteJson("/api/funds/99").andExpect(status().isNotFound());
		api.deleteJson("/api/investors/99").andExpect(status().isNotFound());
	}

	private void createFundAndInvestor() throws Exception {
		postJson("/api/funds", FUND).andExpect(status().isCreated());
		postJson("/api/investors", INVESTOR).andExpect(status().isCreated());
	}

	private String commitment(String amount) {
		return "{\"investorId\": 1, \"amount\": " + amount + "}";
	}

	private ResultActions postJson(String url, String json) throws Exception {
		return api.postJson(url, json);
	}

}
