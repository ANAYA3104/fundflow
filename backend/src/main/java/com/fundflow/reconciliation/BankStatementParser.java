package com.fundflow.reconciliation;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import com.fundflow.common.BadRequestException;
import com.fundflow.common.Money;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Reads and checks the CSV file. If any row is wrong the whole file is rejected, so a file is never
 * half imported.
 */
final class BankStatementParser {

	private static final List<String> COLUMNS = List.of("bank_txn_id", "date", "amount", "reference", "payer_name");

	private static final int MAX_ERRORS_SHOWN = 10;

	private BankStatementParser() {
	}

	static List<BankRow> parse(String csv) {
		String text = csv.startsWith("\uFEFF") ? csv.substring(1) : csv; // Excel adds this invisible character
		CSVFormat format = CSVFormat.DEFAULT.builder()
				.setHeader().setSkipHeaderRecord(true).setTrim(true).setIgnoreEmptyLines(true).get();

		List<BankRow> rows = new ArrayList<>();
		List<String> errors = new ArrayList<>();
		try (CSVParser parser = CSVParser.parse(new StringReader(text), format)) {
			if (!parser.getHeaderNames().containsAll(COLUMNS)) {
				throw new BadRequestException("The file needs these columns: " + String.join(", ", COLUMNS));
			}
			for (CSVRecord record : parser) {
				try {
					rows.add(toRow(record));
				}
				catch (BadRequestException ex) {
					errors.add("Row " + record.getRecordNumber() + ": " + ex.getMessage());
				}
			}
		}
		catch (IOException | UncheckedIOException | IllegalArgumentException ex) {
			throw new BadRequestException("The file is not a valid CSV file");
		}

		if (!errors.isEmpty()) {
			throw new BadRequestException(errors.size() + " invalid row(s), nothing was imported. "
					+ String.join("; ", errors.subList(0, Math.min(errors.size(), MAX_ERRORS_SHOWN))));
		}
		if (rows.isEmpty()) {
			throw new BadRequestException("The file has no transactions");
		}
		return rows;
	}

	private static BankRow toRow(CSVRecord record) {
		if (!record.isConsistent()) {
			throw new BadRequestException("wrong number of columns");
		}
		String bankTxnId = text(record, "bank_txn_id", 60);
		if (bankTxnId.isEmpty()) {
			throw new BadRequestException("bank_txn_id is empty");
		}
		return new BankRow(bankTxnId, date(record.get("date")), amount(record.get("amount")),
				text(record, "reference", 140), text(record, "payer_name", 200));
	}

	private static String text(CSVRecord record, String column, int maxLength) {
		String value = record.get(column);
		if (value.length() > maxLength) {
			throw new BadRequestException(column + " is longer than " + maxLength + " characters");
		}
		return value;
	}

	private static LocalDate date(String value) {
		try {
			return LocalDate.parse(value);
		}
		catch (DateTimeParseException ex) {
			throw new BadRequestException("date must look like 2025-01-31");
		}
	}

	private static BigDecimal amount(String value) {
		// Only plain numbers: 1000 or 1000.5 or 1000.50
		if (!value.matches("\\d{1,17}(\\.\\d{1,2})?") || new BigDecimal(value).signum() == 0) {
			throw new BadRequestException("amount must be a number above 0 with at most 2 decimals");
		}
		return Money.exact(new BigDecimal(value));
	}

}
