package com.fundflow.sample;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class SampleDataLoaderTests {

	@Autowired
	private AutowireCapableBeanFactory beans;

	@Autowired
	private ApiClient api;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void fillsAnEmptyDatabaseOnceAndMatchesTheSampleBankStatement() throws Exception {
		api.emptyTables();
		ApplicationRunner loader = beans.createBean(SampleDataLoader.class); // not active in tests by default

		loader.run(null);
		loader.run(null); // the second run finds data and does nothing

		api.getJson("/api/funds").andExpect(jsonPath("$.length()").value(2));
		assertThat(jdbc.queryForObject("SELECT SUM(debit) - SUM(credit) FROM journal_line", BigDecimal.class))
				.isEqualByComparingTo("0");
		api.uploadCsv("/api/funds/1/bank-statements", Files.readString(Path.of("../sample-data/bank-statement.csv")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.summary.MATCHED").value(1))
				.andExpect(jsonPath("$.summary.SHORT").value(1))
				.andExpect(jsonPath("$.summary.EXCESS").value(1))
				.andExpect(jsonPath("$.summary.UNKNOWN").value(1))
				.andExpect(jsonPath("$.summary.DUPLICATE").value(1));
	}

}
