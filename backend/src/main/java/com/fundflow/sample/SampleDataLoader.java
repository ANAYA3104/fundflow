package com.fundflow.sample;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fundflow.capitalcall.CapitalCall;
import com.fundflow.capitalcall.CapitalCallItem;
import com.fundflow.capitalcall.CapitalCallService;
import com.fundflow.capitalcall.IssueCapitalCallRequest;
import com.fundflow.capitalcall.PaymentService;
import com.fundflow.capitalcall.RecordPaymentRequest;
import com.fundflow.fund.CreateCommitmentRequest;
import com.fundflow.fund.CreateFundRequest;
import com.fundflow.fund.CreateInvestorRequest;
import com.fundflow.fund.Fund;
import com.fundflow.fund.FundService;
import com.fundflow.fund.Investor;
import com.fundflow.fund.InvestorService;
import com.fundflow.waterfall.CreateDistributionRequest;
import com.fundflow.waterfall.DistributionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fills an empty database with made-up funds, so the demo has something to show. It uses the normal
 * services, so all business rules apply and the ledger is correct. Turned on by SAMPLE_DATA=true.
 */
@Component
@ConditionalOnBooleanProperty("fundflow.sample-data")
public class SampleDataLoader implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

	private final FundService fundService;

	private final InvestorService investorService;

	private final CapitalCallService capitalCallService;

	private final PaymentService paymentService;

	private final DistributionService distributionService;

	public SampleDataLoader(FundService fundService, InvestorService investorService,
			CapitalCallService capitalCallService, PaymentService paymentService,
			DistributionService distributionService) {
		this.fundService = fundService;
		this.investorService = investorService;
		this.capitalCallService = capitalCallService;
		this.paymentService = paymentService;
		this.distributionService = distributionService;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!fundService.listFunds().isEmpty() || !investorService.listInvestors().isEmpty()) {
			log.info("The database already has data, so no sample data was added");
			return;
		}
		Investor maple = investor("Maple Pension", "ops@maple.example");
		Investor oak = investor("Oak Endowment", "ops@oak.example");
		Investor cedar = investor("Cedar Family Office", "ops@cedar.example");
		Investor birch = investor("Birch Insurance", "ops@birch.example");
		Investor elm = investor("Elm Foundation", "ops@elm.example");
		alphaFund(maple, oak, cedar);
		harbourFund(maple, oak, birch, elm);
		log.info("Sample data was added");
	}

	/** A young fund. Its first call is unpaid, ready for uploading sample-data/bank-statement.csv. */
	private void alphaFund(Investor maple, Investor oak, Investor cedar) {
		Fund fund = fundService.createFund(new CreateFundRequest("Alpha Fund I", 2025));
		commit(fund, maple, "5000000");
		commit(fund, oak, "3000000");
		commit(fund, cedar, "2000000");
		call(fund, "alpha-1", "2025-01-01", "2025-01-15", "1000000");
	}

	/** An older fund with several calls and one distribution, ready for trying the waterfall. */
	private void harbourFund(Investor maple, Investor oak, Investor birch, Investor elm) {
		Fund fund = fundService.createFund(new CreateFundRequest("Harbour Growth Fund", 2022));
		commit(fund, maple, "40000000");
		commit(fund, oak, "30000000");
		commit(fund, birch, "20000000");
		commit(fund, elm, "10000000");

		payInFull(call(fund, "harbour-1", "2022-03-01", "2022-03-15", "60000000").getItems());
		payInFull(call(fund, "harbour-2", "2023-06-01", "2023-06-15", "25000000").getItems());
		distributionService.createDistribution(fund.getId(), new CreateDistributionRequest(
				"sample:harbour-1", LocalDate.parse("2024-12-31"), new BigDecimal("50000000")));
		// Only the first two investors have paid the latest call
		payInFull(call(fund, "harbour-3", "2026-10-01", "2026-10-15", "10000000").getItems().subList(0, 2));
	}

	private Investor investor(String name, String email) {
		return investorService.createInvestor(new CreateInvestorRequest(name, email));
	}

	private void commit(Fund fund, Investor investor, String amount) {
		fundService.addCommitment(fund.getId(),
				new CreateCommitmentRequest(investor.getId(), new BigDecimal(amount)));
	}

	private CapitalCall call(Fund fund, String key, String callDate, String dueDate, String amount) {
		return capitalCallService.issueCall(fund.getId(), new IssueCapitalCallRequest("sample:" + key,
				LocalDate.parse(callDate), LocalDate.parse(dueDate), new BigDecimal(amount)));
	}

	private void payInFull(List<CapitalCallItem> items) {
		for (CapitalCallItem item : items) {
			paymentService.recordPayment(item.getId(), new RecordPaymentRequest("sample:" + item.getReference(),
					item.getCapitalCall().getDueDate(), item.getAmount()));
		}
	}

}
