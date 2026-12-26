package com.fundflow.reconciliation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DismissTransactionRequest(@NotBlank @Size(max = 300) String reason) {
}
