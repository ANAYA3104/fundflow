package com.fundflow.waterfall;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.fundflow.capitalcall.Contribution;
import com.fundflow.capitalcall.PaymentService;
import com.fundflow.common.ConflictException;
import com.fundflow.common.Money;
import com.fundflow.common.NotFoundException;
import com.fundflow.common.ProRata;
import com.fundflow.fund.Commitment;
import com.fundflow.fund.CommitmentRepository;
import com.fundflow.fund.Fund;
import com.fundflow.fund.FundService;
import com.fundflow.fund.Investor;
import com.fundflow.ledger.Account;
import com.fundflow.ledger.JournalLine;
import com.fundflow.ledger.LedgerService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Business rules for paying out proceeds through the waterfall. */
@Service
@Transactional(readOnly = true)
public class DistributionService {

	private final DistributionRepository distributions;

	private final CommitmentRepository commitments;

	private final PaymentService paymentService;

	private final FundService fundService;

	private final LedgerService ledgerService;

	public DistributionService(DistributionRepository distributions, CommitmentRepository commitments,
			PaymentService paymentService, FundService fundService, LedgerService ledgerService) {
		this.distributions = distributions;
		this.commitments = commitments;
		this.paymentService = paymentService;
		this.fundService = fundService;
		this.ledgerService = ledgerService;
	}

	@Transactional
	public Distribution createDistribution(Long fundId, CreateDistributionRequest request) {
		Fund fund = fundService.lockFund(fundId);

		Optional<Distribution> earlier = distributions.findByIdempotencyKey(request.idempotencyKey());
		if (earlier.isPresent()) {
			if (!earlier.get().matches(fundId, request)) {
				throw new ConflictException("This idempotency key was already used for a different distribution");
			}
			return earlier.get();
		}

		Distribution distribution = distributions.save(
				calculate(fund, request.distributionDate(), request.amount(), request.idempotencyKey()));
		fund.recordDistribution(distribution.getDistributionDate());
		postToLedger(distribution);
		return distribution;
	}

	/** Runs the same calculation without saving anything. */
	public Distribution preview(Long fundId, PreviewDistributionRequest request) {
		return calculate(fundService.getFund(fundId), request.distributionDate(), request.amount(), null);
	}

	public List<Distribution> listDistributions(Long fundId) {
		fundService.getFund(fundId);
		return distributions.findByFundIdOrderById(fundId);
	}

	public Distribution getDistribution(Long id) {
		return distributions.findWithItemsById(id)
				.orElseThrow(() -> new NotFoundException("Distribution " + id + " not found"));
	}

	private Distribution calculate(Fund fund, LocalDate date, BigDecimal amount, String idempotencyKey) {
		if (fund.getLastDistributionDate() != null && date.isBefore(fund.getLastDistributionDate())) {
			throw new ConflictException(
					"The date cannot be before the last distribution on " + fund.getLastDistributionDate());
		}
		List<Contribution> contributions = paymentService.listContributions(fund.getId(), date);
		if (contributions.isEmpty()) {
			throw new ConflictException("No capital was paid in by " + date);
		}

		// Share the money between investors by the capital they paid in
		List<Investor> investors = commitments.findByFundIdOrderById(fund.getId()).stream()
				.map(Commitment::getInvestor).toList();
		List<BigDecimal> paidIn = investors.stream().map(investor -> paidIn(investor, contributions)).toList();
		Distribution distribution = new Distribution(fund, date, amount, idempotencyKey);
		List<BigDecimal> shares = ProRata.split(distribution.getTotalAmount(), paidIn);

		// Then run each investor's share through their own waterfall
		List<Distribution> earlierDistributions = distributions.findByFundIdOrderById(fund.getId());
		for (int i = 0; i < investors.size(); i++) {
			if (shares.get(i).signum() > 0) {
				InvestorWaterfall waterfall = replayHistory(investors.get(i), contributions, earlierDistributions);
				distribution.addItem(investors.get(i), waterfall.distribute(date, shares.get(i)));
			}
		}
		return distribution;
	}

	private BigDecimal paidIn(Investor investor, List<Contribution> contributions) {
		return contributions.stream()
				.filter(contribution -> contribution.investorId().equals(investor.getId()))
				.map(Contribution::amount)
				.reduce(Money.ZERO, BigDecimal::add);
	}

	/** Repeats everything that happened to this investor in date order. On the same day, payments go first. */
	private InvestorWaterfall replayHistory(Investor investor, List<Contribution> contributions,
			List<Distribution> earlierDistributions) {
		record Event(LocalDate date, boolean isDistribution, BigDecimal amount) {
		}
		List<Event> events = new ArrayList<>();
		for (Contribution contribution : contributions) {
			if (contribution.investorId().equals(investor.getId())) {
				events.add(new Event(contribution.date(), false, contribution.amount()));
			}
		}
		for (Distribution earlier : earlierDistributions) {
			for (DistributionItem item : earlier.getItems()) {
				if (item.getInvestor().getId().equals(investor.getId())) {
					events.add(new Event(earlier.getDistributionDate(), true, item.getTiers().allocated()));
				}
			}
		}
		events.sort(Comparator.comparing(Event::date).thenComparing(Event::isDistribution));

		InvestorWaterfall waterfall = new InvestorWaterfall();
		for (Event event : events) {
			if (event.isDistribution()) {
				waterfall.distribute(event.date(), event.amount());
			}
			else {
				waterfall.contribute(event.date(), event.amount());
			}
		}
		return waterfall;
	}

	/** Two events: the proceeds arrive in the bank, then they are paid out to the investors and the GP. */
	private void postToLedger(Distribution distribution) {
		Long fundId = distribution.getFund().getId();
		LocalDate date = distribution.getDistributionDate();
		BigDecimal total = distribution.getTotalAmount();

		ledgerService.post(fundId, date, "Proceeds received for distribution " + distribution.getId(),
				"proceeds:" + distribution.getId(),
				List.of(JournalLine.debit(Account.CASH, null, total),
						JournalLine.credit(Account.INVESTMENT_PROCEEDS, null, total)));

		List<JournalLine> lines = new ArrayList<>();
		for (DistributionItem item : distribution.getItems()) {
			Long investorId = item.getInvestor().getId();
			addDebit(lines, Account.DISTRIBUTIONS_TO_INVESTORS, investorId, item.getTiers().investorTotal());
			addDebit(lines, Account.DISTRIBUTIONS_TO_GP, investorId, item.getTiers().gpTotal());
		}
		lines.add(JournalLine.credit(Account.CASH, null, total));
		ledgerService.post(fundId, date, "Distribution " + distribution.getId() + " paid out",
				"distribution:" + distribution.getId(), lines);
	}

	private void addDebit(List<JournalLine> lines, Account account, Long investorId, BigDecimal amount) {
		if (amount.signum() > 0) { // the ledger does not accept empty lines
			lines.add(JournalLine.debit(account, investorId, amount));
		}
	}

}
