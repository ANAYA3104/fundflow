package com.fundflow.reconciliation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fundflow.common.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Fast tests of reading the CSV file. No Spring and no database. */
class BankStatementParserTests {

	private static final String HEADER = "bank_txn_id,date,amount,reference,payer_name\n";

	@Test
	void readsRowsWithQuotesSpacesAndEmptyLines() {
		assertThat(BankStatementParser.parse(HEADER + "T1, 2025-01-10 ,1000.5,CALL1-INV1,\"Birch, Ltd\"\n\n"))
				.containsExactly(new BankRow("T1", LocalDate.of(2025, 1, 10), new BigDecimal("1000.50"),
						"CALL1-INV1", "Birch, Ltd"));
	}

	@Test
	void acceptsAFileSavedByExcel() {
		assertThat(BankStatementParser.parse("\uFEFF" + HEADER.replace("\n", "\r\n") + "T1,2025-01-10,5,R,P\r\n"))
				.hasSize(1);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = {
			"T1,10/01/2025,5,R,P      | date must look like",
			"T1,2025-01-10,-5,R,P     | amount must be",
			"T1,2025-01-10,0.00,R,P   | amount must be",
			"T1,2025-01-10,5.123,R,P  | amount must be",
			"T1,2025-01-10,1e5,R,P    | amount must be",
			"T1,2025-01-10,abc,R,P    | amount must be",
			",2025-01-10,5,R,P        | bank_txn_id is empty",
			"T1,2025-01-10,5          | wrong number of columns" })
	void explainsWhatIsWrongWithARow(String row, String message) {
		assertRejected(HEADER + "T0,2025-01-10,5,R,P\n" + row, "Row 2: " + message);
	}

	@Test
	void rejectsFilesWithoutTheRightColumnsOrRows() {
		assertRejected("", "needs these columns");
		assertRejected("id,amount\n1,5\n", "needs these columns");
		assertRejected(HEADER, "no transactions");
		assertRejected(HEADER + "T1,2025-01-10,5,R,\"never closed\n", "not a valid CSV");
	}

	private void assertRejected(String csv, String message) {
		assertThatThrownBy(() -> BankStatementParser.parse(csv))
				.isInstanceOf(BadRequestException.class)
				.hasMessageContaining(message);
	}

}
