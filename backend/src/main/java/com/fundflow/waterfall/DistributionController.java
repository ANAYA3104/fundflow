package com.fundflow.waterfall;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DistributionController {

	private final DistributionService distributionService;

	public DistributionController(DistributionService distributionService) {
		this.distributionService = distributionService;
	}

	@PostMapping("/funds/{fundId}/distributions")
	@ResponseStatus(HttpStatus.CREATED)
	public DistributionResponse createDistribution(@PathVariable Long fundId,
			@Valid @RequestBody CreateDistributionRequest request) {
		return DistributionResponse.from(distributionService.createDistribution(fundId, request));
	}

	@PostMapping("/funds/{fundId}/distributions/preview")
	public DistributionResponse preview(@PathVariable Long fundId,
			@Valid @RequestBody PreviewDistributionRequest request) {
		return DistributionResponse.from(distributionService.preview(fundId, request));
	}

	@GetMapping("/funds/{fundId}/distributions")
	public List<DistributionResponse> listDistributions(@PathVariable Long fundId) {
		return distributionService.listDistributions(fundId).stream().map(DistributionResponse::from).toList();
	}

	@GetMapping("/distributions/{id}")
	public DistributionResponse getDistribution(@PathVariable Long id) {
		return DistributionResponse.from(distributionService.getDistribution(id));
	}

}
