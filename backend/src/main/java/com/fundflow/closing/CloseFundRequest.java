package com.fundflow.closing;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;

public record CloseFundRequest(@NotNull LocalDate closingDate) {
}
