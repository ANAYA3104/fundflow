package com.fundflow.fund;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFundRequest(
		@NotBlank @Size(max = 200) String name,
		@NotNull @Min(1950) @Max(2100) Integer vintageYear) {
}
