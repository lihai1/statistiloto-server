package com.statistiloto.server.dto.response;

import java.time.LocalDate;
import java.util.List;

/** The newest draw in the archive. */
public record LatestDrawResponse(
    int drawNumber,
    LocalDate drawDate,
    List<Integer> numbers,
    int strong
) {}
