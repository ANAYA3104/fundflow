package com.fundflow.reconciliation;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.fundflow.capitalcall.CapitalCallItem;
import com.fundflow.capitalcall.CapitalCallService;
import com.fundflow.capitalcall.Payment;
import com.fundflow.capitalcall.PaymentService;
import com.fundflow.capitalcall.RecordPaymentRequest;
import com.fundflow.common.ConflictException;
import com.fundflow.common.Money;
import com.fundflow.common.NotFoundException;
import com.fundflow.fund.Fund;
import com.fundflow.fund.FundService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Compares bank statements with what investors owe, and records the payments it is sure about. */
@Service
@Transactional(readOnly = true)
public class ReconciliationService {

	private final BankStatementRepository statements;

	private final BankTransactionRepository transactions;

	private final CapitalCallService capitalCallService;

	private final PaymentService paymentService;

	private final FundService fundService;

	public ReconciliationService(BankStatementRepository statements, BankTransactionRepository transactions,
			CapitalCallService capitalCallService, PaymentService paymentService, FundService fundService) {
		this.statements = statements;
		this.transactions = transactions;
		this.capitalCallService = capitalCallService;
		this.paymentService = paymentService;
		this.fundService = fundService;
	}

	/** Imports a whole file in one transaction: either every row is saved or none. */
	@Transactional
	public BankStatement importStatement(Long fundId, String fileName, String csv) {
		List<BankRow> rows = BankStatementParser.parse(csv);
		// The same file uploaded twice at the same moment: the second waits, then finds only duplicates
		Fund fund = fundService.lockFund(fundId);

		BankStatement statement = statements.save(new BankStatement(fundId, fileName, Instant.now()));
		for (BankRow row : rows) {
			// Saved one by one, so a row also sees the rows above it in the same file
			statement.getTransactions().add(transactions.save(reconcile(fund, statement, row)));
		}
		return statement;
	}

	private BankTransaction reconcile(Fund fund, BankStatement statement, BankRow row) {
		Optional<BankTransaction> original = transactions.findByFundIdAndBankTxnIdAndResultNot(
				fund.getId(), row.bankTxnId(), MatchResult.DUPLICATE);
		if (original.isPresent()) {
			BankTransaction duplicate = new BankTransaction(statement, row, MatchResult.DUPLICATE);
			duplicate.dismissed(original.get().hasSameDetailsAs(row) ? "Already imported"
					: "Already imported with different details. Check this with the bank.");
			return duplicate;
		}

		Optional<CapitalCallItem> found = capitalCallService.findItemByReference(fund.getId(), row.reference());
		if (found.isEmpty()) {
			BankTransaction unknown = new BankTransaction(statement, row, MatchResult.UNKNOWN);
			unknown.needsReview("No capital call in this fund has this reference");
			return unknown;
		}

		CapitalCallItem item = found.get();
		BigDecimal outstanding = item.getOutstandingAmount();
		MatchResult result = compare(row.amount(), outstanding);
		BankTransaction transaction = new BankTransaction(statement, row, result);
		if (result == MatchResult.EXCESS) {
			transaction.needsReview("Only " + Money.format(outstanding) + " is outstanding");
		}
		else if (fund.isSettledOn(row.date())) {
			transaction.needsReview("Dated on or before the last distribution, so it needs a later payment date");
		}
		else {
			Payment payment = recordPayment(transaction, item.getId(), row.amount(), row.date());
			transaction.posted(payment.getId(), result == MatchResult.MATCHED ? "Paid in full"
					: Money.format(item.getOutstandingAmount()) + " is still outstanding");
		}
		return transaction;
	}

	private MatchResult compare(BigDecimal paid, BigDecimal outstanding) {
		int comparison = paid.compareTo(outstanding);
		if (comparison == 0) {
			return MatchResult.MATCHED;
		}
		return comparison < 0 ? MatchResult.SHORT : MatchResult.EXCESS;
	}

	/** A person decides which investor the money belongs to, and how much of it to record. */
	@Transactional
	public BankTransaction apply(Long transactionId, ApplyTransactionRequest request) {
		BankTransaction transaction = lockForReview(transactionId);
		CapitalCallItem item = capitalCallService.getItem(transaction.getFundId(), request.itemId());
		if (request.amount().compareTo(transaction.getAmount()) > 0) {
			throw new ConflictException("The bank transaction is only " + Money.format(transaction.getAmount()));
		}

		LocalDate date = request.paymentDate() != null ? request.paymentDate() : transaction.getTransactionDate();
		Payment payment = recordPayment(transaction, item.getId(), request.amount(), date);
		BigDecimal rest = transaction.getAmount().subtract(payment.getAmount());
		transaction.posted(payment.getId(), "Applied " + Money.format(payment.getAmount()) + " to " + item.getReference()
				+ (rest.signum() > 0 ? ". Return " + Money.format(rest) + " to the payer." : ""));
		return transaction;
	}

	/** A person decides that no payment should be recorded, for example because the money was sent back. */
	@Transactional
	public BankTransaction dismiss(Long transactionId, DismissTransactionRequest request) {
		BankTransaction transaction = lockForReview(transactionId);
		transaction.dismissed(request.reason());
		return transaction;
	}

	public List<BankStatement> listStatements(Long fundId) {
		fundService.getFund(fundId);
		return statements.findByFundIdOrderById(fundId);
	}

	public List<BankTransaction> listNeedsReview(Long fundId) {
		fundService.getFund(fundId);
		return transactions.findByFundIdAndStatusOrderById(fundId, ReviewStatus.NEEDS_REVIEW);
	}

	/** Locks the fund before reading, so two people cannot resolve the same transaction. */
	private BankTransaction lockForReview(Long transactionId) {
		Long fundId = transactions.findFundId(transactionId).orElseThrow(() -> notFound(transactionId));
		fundService.lockFund(fundId);
		BankTransaction transaction = transactions.findById(transactionId).orElseThrow(() -> notFound(transactionId));
		if (transaction.getStatus() != ReviewStatus.NEEDS_REVIEW) {
			throw new ConflictException("Bank transaction " + transactionId + " is already resolved");
		}
		return transaction;
	}

	private NotFoundException notFound(Long transactionId) {
		return new NotFoundException("Bank transaction " + transactionId + " not found");
	}

	/** The key contains the bank's own id, so one bank transaction can never pay twice. */
	private Payment recordPayment(BankTransaction transaction, Long itemId, BigDecimal amount, LocalDate date) {
		String key = "bank:" + transaction.getFundId() + ":" + transaction.getBankTxnId();
		return paymentService.recordPayment(itemId, new RecordPaymentRequest(key, date, amount));
	}

}
