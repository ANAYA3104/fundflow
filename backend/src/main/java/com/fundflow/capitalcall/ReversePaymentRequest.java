package com.fundflow.capitalcall;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record ReversePaymentRequest(@NotNull LocalDate reversalDate) {
}
