package com.fundflow.ledger;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fundflow.ApiClient;
import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@IntegrationTest
class LedgerServiceTests {

	@Autowired
	private LedgerService ledger;

	@Autowired
	private TransactionTemplate transaction;

	@Autowired
	private ApiClient api;

	@Autowired
	private JdbcTemplate jdbc;

	@BeforeEach
	void createFund() throws Exception {
		api.emptyTables();
		api.postJson("/api/funds", """
				{"name": "Alpha Fund I", "vintageYear": 2025}""");
	}

	@Test
	void rejectsAnEntryThatDoesNotBalance() {
		assertThatThrownBy(() -> postInTransaction("k1", "100", "99.99"))
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("not balanced");
	}

	@Test
	void sameKeyCannotBePostedTwice() {
		postInTransaction("k1", "100", "100");

		assertThatThrownBy(() -> postInTransaction("k1", "100", "100"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void postingNeedsASurroundingTransaction() {
		assertThatThrownBy(() -> post("k1", "100", "100")).isInstanceOf(IllegalTransactionStateException.class);
	}

	@Test
	void databaseRefusesToChangeOrDeleteEntries() {
		postInTransaction("k1", "100", "100");

		for (String sql : List.of("UPDATE journal_entry SET description = 'changed'", "DELETE FROM journal_entry",
				"UPDATE journal_line SET debit = 1", "DELETE FROM journal_line")) {
			assertThatThrownBy(() -> jdbc.update(sql))
					.isInstanceOf(DataAccessException.class)
					.hasMessageContaining("cannot be changed or deleted");
		}
	}

	private void postInTransaction(String key, String debit, String credit) {
		transaction.executeWithoutResult(status -> post(key, debit, credit));
	}

	private void post(String key, String debit, String credit) {
		ledger.post(1L, LocalDate.of(2025, 1, 1), "Test entry", key,
				List.of(JournalLine.debit(Account.CASH, null, new BigDecimal(debit)),
						JournalLine.credit(Account.CONTRIBUTED_CAPITAL, null, new BigDecimal(credit))));
	}

}
