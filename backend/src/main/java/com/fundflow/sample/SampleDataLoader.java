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
		Investor sahyadri = investor("Sahyadri Pension Trust", "ops@sahyadri.example");
		Investor nilgiri = investor("Nilgiri Endowment", "ops@nilgiri.example");
		Investor aravalli = investor("Aravalli Family Office", "ops@aravalli.example");
		Investor vindhya = investor("Vindhya Insurance", "ops@vindhya.example");
		Investor konkan = investor("Konkan Foundation", "ops@konkan.example");
		alphaFund(sahyadri, nilgiri, aravalli);
		harbourFund(sahyadri, nilgiri, vindhya, konkan);
		log.info("Sample data was added");
	}

	/** A young fund. Its first call is unpaid, ready for uploading sample-data/bank-statement.csv. */
	private void alphaFund(Investor sahyadri, Investor nilgiri, Investor aravalli) {
		Fund fund = fundService.createFund(new CreateFundRequest("Alpha Fund I", 2025));
		commit(fund, sahyadri, "500000000");
		commit(fund, nilgiri, "300000000");
		commit(fund, aravalli, "200000000");
		call(fund, "alpha-1", "2025-01-01", "2025-01-15", "100000000");
	}

	/** An older fund with several calls and one distribution, ready for trying the waterfall. */
	private void harbourFund(Investor sahyadri, Investor nilgiri, Investor vindhya, Investor konkan) {
		Fund fund = fundService.createFund(new CreateFundRequest("Harbour Growth Fund", 2022));
		commit(fund, sahyadri, "400000000");
		commit(fund, nilgiri, "300000000");
		commit(fund, vindhya, "200000000");
		commit(fund, konkan, "100000000");

		payInFull(call(fund, "harbour-1", "2022-03-01", "2022-03-15", "600000000").getItems());
		payInFull(call(fund, "harbour-2", "2023-06-01", "2023-06-15", "250000000").getItems());
		distributionService.createDistribution(fund.getId(), new CreateDistributionRequest(
				"sample:harbour-1", LocalDate.parse("2024-12-31"), new BigDecimal("500000000")));
		// Only the first two investors have paid the latest call
		payInFull(call(fund, "harbour-3", "2026-10-01", "2026-10-15", "100000000").getItems().subList(0, 2));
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
