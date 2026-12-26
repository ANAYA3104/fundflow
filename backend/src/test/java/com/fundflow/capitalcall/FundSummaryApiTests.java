package com.fundflow.capitalcall;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class FundSummaryApiTests {

	@Autowired
	private ApiClient api;

	@BeforeEach
	void emptyTables() {
		api.emptyTables();
	}

	/** Two commitments and two calls: joining them in one query would count amounts twice. */
	@Test
	void addsUpEachFundSeparately() throws Exception {
		created("/api/funds", """
				{"name": "Alpha Fund I", "vintageYear": 2025}""");
		created("/api/funds", """
				{"name": "New Fund", "vintageYear": 2026}""");
		created("/api/investors", """
				{"name": "Maple Pension", "email": "ops@maple.example"}""");
		created("/api/investors", """
				{"name": "Oak Endowment", "email": "ops@oak.example"}""");
		created("/api/funds/1/commitments", """
				{"investorId": 1, "amount": 6000}""");
		created("/api/funds/1/commitments", """
				{"investorId": 2, "amount": 4000.50}""");
		created("/api/funds/1/capital-calls", call("c1", "1000"));
		created("/api/funds/1/capital-calls", call("c2", "500.25"));

		api.getJson("/api/funds/summaries")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].name").value("Alpha Fund I"))
				.andExpect(jsonPath("$[0].investorCount").value(2))
				.andExpect(jsonPath("$[0].committed").value(10000.50))
				.andExpect(jsonPath("$[0].called").value(1500.25))
				.andExpect(jsonPath("$[1].name").value("New Fund"))
				.andExpect(jsonPath("$[1].investorCount").value(0))
				.andExpect(jsonPath("$[1].committed").value(0))
				.andExpect(jsonPath("$[1].called").value(0));
	}

	private void created(String url, String json) throws Exception {
		api.postJson(url, json).andExpect(status().isCreated());
	}

	private String call(String key, String amount) {
		return """
				{"idempotencyKey": "%s", "callDate": "2025-01-01", "dueDate": "2025-01-15", "amount": %s}"""
				.formatted(key, amount);
	}

}
