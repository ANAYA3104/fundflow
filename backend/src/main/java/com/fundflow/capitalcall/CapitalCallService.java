package com.fundflow.capitalcall;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.fundflow.capitalcall.CapitalCallAllocator.Position;
import com.fundflow.capitalcall.CapitalCallItemRepository.CalledAmount;
import com.fundflow.common.BadRequestException;
import com.fundflow.common.ConflictException;
import com.fundflow.common.Money;
import com.fundflow.common.NotFoundException;
import com.fundflow.fund.Commitment;
import com.fundflow.fund.CommitmentRepository;
import com.fundflow.fund.Fund;
import com.fundflow.fund.FundService;
import com.fundflow.ledger.Account;
import com.fundflow.ledger.JournalLine;
import com.fundflow.ledger.LedgerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for issuing capital calls. */
@Service
@Transactional(readOnly = true)
public class CapitalCallService {

	private final CapitalCallRepository calls;

	private final CapitalCallItemRepository items;

	private final CommitmentRepository commitments;

	private final FundService fundService;

	private final LedgerService ledgerService;

	public CapitalCallService(CapitalCallRepository calls, CapitalCallItemRepository items,
			CommitmentRepository commitments, FundService fundService, LedgerService ledgerService) {
		this.calls = calls;
		this.items = items;
		this.commitments = commitments;
		this.fundService = fundService;
		this.ledgerService = ledgerService;
	}

	@Transactional
	public CapitalCall issueCall(Long fundId, IssueCapitalCallRequest request) {
		if (request.dueDate().isBefore(request.callDate())) {
			throw new BadRequestException("The due date cannot be before the call date");
		}

		// From here on, a second call for the same fund waits until this one is finished
		Fund fund = fundService.lockFund(fundId);

		Optional<CapitalCall> earlier = calls.findByIdempotencyKey(request.idempotencyKey());
		if (earlier.isPresent()) {
			if (!earlier.get().matches(fundId, request)) {
				throw new ConflictException("This idempotency key was already used for a different capital call");
			}
			return earlier.get();
		}

		List<Commitment> fundCommitments = commitments.findByFundIdOrderById(fundId);
		List<Position> positions = positions(fundId, fundCommitments);
		BigDecimal unfunded = positions.stream().map(Position::unfunded).reduce(Money.ZERO, BigDecimal::add);
		if (request.amount().compareTo(unfunded) > 0) {
			throw new ConflictException("The call exceeds the unfunded commitment of " + Money.format(unfunded));
		}

		CapitalCall call = calls.save(new CapitalCall(fund, request.callDate(), request.dueDate(),
				request.amount(), request.idempotencyKey()));
		List<BigDecimal> shares = CapitalCallAllocator.allocate(call.getTotalAmount(), positions);
		for (int i = 0; i < shares.size(); i++) {
			if (shares.get(i).signum() > 0) { // a very small call can leave someone with nothing to pay
				call.addItem(fundCommitments.get(i), shares.get(i));
			}
		}
		calls.flush(); // saves the items now, so they have ids for whoever uses the result
		fund.closeToNewCommitments();
		postToLedger(call);
		return call;
	}

	public List<CapitalCall> listCalls(Long fundId) {
		fundService.getFund(fundId);
		return calls.findByFundIdOrderById(fundId);
	}

	public List<FundSummary> listFundSummaries() {
		return calls.findFundSummaries();
	}

	public CapitalCall getCall(Long id) {
		return calls.findWithItemsById(id)
				.orElseThrow(() -> new NotFoundException("Capital call " + id + " not found"));
	}

	public CapitalCallItem getItem(Long fundId, Long itemId) {
		return items.findInFund(fundId, itemId).orElseThrow(
				() -> new NotFoundException("Capital call item " + itemId + " not found in fund " + fundId));
	}

	/** Finds what an investor owes by the payment reference on their bank transfer. */
	public Optional<CapitalCallItem> findItemByReference(Long fundId, String reference) {
		return items.findInFundByReference(fundId, reference);
	}

	private List<Position> positions(Long fundId, List<Commitment> fundCommitments) {
		Map<Long, BigDecimal> called = items.findCalledAmounts(fundId).stream()
				.collect(Collectors.toMap(CalledAmount::commitmentId, CalledAmount::amount));
		return fundCommitments.stream()
				.map(c -> new Position(c.getAmount(), called.getOrDefault(c.getId(), Money.ZERO)))
				.toList();
	}

	/** The investors now owe money (debit receivable), which increases their capital (credit capital). */
	private void postToLedger(CapitalCall call) {
		List<JournalLine> lines = new ArrayList<>();
		for (CapitalCallItem item : call.getItems()) {
			Long investorId = item.getCommitment().getInvestor().getId();
			lines.add(JournalLine.debit(Account.CAPITAL_CALLS_RECEIVABLE, investorId, item.getAmount()));
			lines.add(JournalLine.credit(Account.CONTRIBUTED_CAPITAL, investorId, item.getAmount()));
		}
		ledgerService.post(call.getFund().getId(), call.getCallDate(), "Capital call " + call.getId() + " issued",
				"capital-call:" + call.getId(), lines);
	}

}
