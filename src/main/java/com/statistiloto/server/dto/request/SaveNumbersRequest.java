package com.statistiloto.server.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

/**
 * Request to save a set of lottery numbers for the authenticated user.
 * Regular numbers are 1-37; {@code willBe} holds the strong number, 1-7.
 */
public record SaveNumbersRequest(
    @NotNull String category,
    @NotEmpty List<@NotNull @Min(1) @Max(37) Integer> numbers,
    List<@NotNull @Min(1) @Max(7) Integer> willBe,
    LocalDate dateFrom,
    LocalDate dateTo
) {}
