package com.fundflow.capitalcall;

import java.util.List;
import java.util.Optional;

import com.fundflow.common.BadRequestException;
import com.fundflow.common.ConflictException;
import com.fundflow.common.NotFoundException;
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

	private final LedgerService ledgerService;

	public PaymentService(PaymentRepository payments, CapitalCallItemRepository items, LedgerService ledgerService) {
		this.payments = payments;
		this.items = items;
		this.ledgerService = ledgerService;
	}

	@Transactional
	public Payment recordPayment(Long itemId, RecordPaymentRequest request) {
		// From here on, a second payment for the same item waits until this one is finished
		CapitalCallItem item = lockItem(itemId);

		Optional<Payment> earlier = payments.findByIdempotencyKey(request.idempotencyKey());
		if (earlier.isPresent()) {
			if (!earlier.get().matches(itemId, request)) {
				throw new ConflictException("This idempotency key was already used for a different payment");
			}
			return earlier.get();
		}

		if (request.amount().compareTo(item.getOutstandingAmount()) > 0) {
			throw new ConflictException(
					"The payment exceeds the outstanding amount of " + item.getOutstandingAmount());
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
		Long itemId = payments.findItemId(paymentId).orElseThrow(() -> paymentNotFound(paymentId));
		CapitalCallItem item = lockItem(itemId);
		Payment payment = payments.findById(paymentId).orElseThrow(() -> paymentNotFound(paymentId));

		if (payment.getReversedOn() != null) {
			throw new ConflictException("Payment " + paymentId + " is already reversed");
		}
		if (request.reversalDate().isBefore(payment.getPaymentDate())) {
			throw new BadRequestException("The reversal date cannot be before the payment date");
		}

		payment.markReversed(request.reversalDate());
		item.removePayment(payment.getAmount());
		ledgerService.reverse(payment.ledgerKey(), request.reversalDate(), "Reversal of payment " + paymentId);
		return payment;
	}

	public List<Payment> listPayments(Long itemId) {
		if (!items.existsById(itemId)) {
			throw itemNotFound(itemId);
		}
		return payments.findByItemIdOrderById(itemId);
	}

	private CapitalCallItem lockItem(Long itemId) {
		return items.findWithLockById(itemId).orElseThrow(() -> itemNotFound(itemId));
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
