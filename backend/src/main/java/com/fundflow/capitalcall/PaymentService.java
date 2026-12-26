package com.fundflow.capitalcall;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import com.fundflow.common.BadRequestException;
import com.fundflow.common.ConflictException;
import com.fundflow.common.Money;
import com.fundflow.common.NotFoundException;
import com.fundflow.fund.Fund;
import com.fundflow.fund.FundService;
import com.fundflow.ledger.Account;
import com.fundflow.ledger.JournalLine;
import com.fundflow.ledger.LedgerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for payments that investors make against a capital call. */
@Service
@Transactional(readOnly = true)
public class PaymentService {

	private final PaymentRepository payments;

	private final CapitalCallItemRepository items;

	private final FundService fundService;

	private final LedgerService ledgerService;

	public PaymentService(PaymentRepository payments, CapitalCallItemRepository items, FundService fundService,
			LedgerService ledgerService) {
		this.payments = payments;
		this.items = items;
		this.fundService = fundService;
		this.ledgerService = ledgerService;
	}

	@Transactional
	public Payment recordPayment(Long itemId, RecordPaymentRequest request) {
		Long fundId = items.findFundId(itemId).orElseThrow(() -> itemNotFound(itemId));
		// From here on, other money events for the same fund wait until this one is finished.
		// The item is read after locking, so its paid amount is up to date.
		Fund fund = fundService.lockFund(fundId);
		CapitalCallItem item = items.findById(itemId).orElseThrow(() -> itemNotFound(itemId));

		Optional<Payment> earlier = payments.findByIdempotencyKey(request.idempotencyKey());
		if (earlier.isPresent()) {
			if (!earlier.get().matches(itemId, request)) {
				throw new ConflictException("This idempotency key was already used for a different payment");
			}
			return earlier.get();
		}

		rejectIfSettled(fund, request.paymentDate());
		if (request.amount().compareTo(item.getOutstandingAmount()) > 0) {
			throw new ConflictException(
					"The payment exceeds the outstanding amount of " + Money.format(item.getOutstandingAmount()));
		}

		Payment payment = payments.save(
				new Payment(item, request.amount(), request.paymentDate(), request.idempotencyKey()));
		item.addPayment(payment.getAmount());
		postToLedger(payment);
		return payment;
	}

	/** Undoes a payment recorded by mistake. Both the payment and its ledger entry stay visible. */
	@Transactional
	public Payment reversePayment(Long paymentId, ReversePaymentRequest request) {
		Long fundId = payments.findFundId(paymentId).orElseThrow(() -> paymentNotFound(paymentId));
		Fund fund = fundService.lockFund(fundId);
		Payment payment = payments.findById(paymentId).orElseThrow(() -> paymentNotFound(paymentId));

		if (payment.getReversedOn() != null) {
			throw new ConflictException("Payment " + paymentId + " is already reversed");
		}
		if (request.reversalDate().isBefore(payment.getPaymentDate())) {
			throw new BadRequestException("The reversal date cannot be before the payment date");
		}
		rejectIfSettled(fund, payment.getPaymentDate());

		payment.markReversed(request.reversalDate());
		payment.getItem().removePayment(payment.getAmount());
		ledgerService.reverse(payment.ledgerKey(), request.reversalDate(), "Reversal of payment " + paymentId);
		return payment;
	}

	public List<Payment> listPayments(Long itemId) {
		if (!items.existsById(itemId)) {
			throw itemNotFound(itemId);
		}
		return payments.findByItemIdOrderById(itemId);
	}

	/** The capital each investor has paid in up to a date. The waterfall is based on this. */
	public List<Contribution> listContributions(Long fundId, LocalDate date) {
		return payments.findContributions(fundId, date);
	}

	private void rejectIfSettled(Fund fund, LocalDate paymentDate) {
		if (fund.isSettledOn(paymentDate)) {
			throw new ConflictException("Payments up to " + fund.getLastDistributionDate()
					+ " are locked because a distribution has already used them");
		}
	}

	private NotFoundException itemNotFound(Long itemId) {
		return new NotFoundException("Capital call item " + itemId + " not found");
	}

	private NotFoundException paymentNotFound(Long paymentId) {
		return new NotFoundException("Payment " + paymentId + " not found");
	}

	/** Cash goes up (debit cash) and the investor owes less (credit receivable). */
	private void postToLedger(Payment payment) {
		CapitalCallItem item = payment.getItem();
		Long fundId = item.getCapitalCall().getFund().getId();
		Long investorId = item.getCommitment().getInvestor().getId();
		ledgerService.post(fundId, payment.getPaymentDate(), "Payment received for " + item.getReference(),
				payment.ledgerKey(),
				List.of(JournalLine.debit(Account.CASH, investorId, payment.getAmount()),
						JournalLine.credit(Account.CAPITAL_CALLS_RECEIVABLE, investorId, payment.getAmount())));
	}

}
