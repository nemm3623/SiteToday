package com.example.sitetoday.staffing.presentation.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.*;

public record RegisterLaborRequest(@NotNull LocalDateTime startsAt, @NotNull LocalDateTime endsAt,
                           @NotBlank String workDescription, @NotNull @Positive Integer workerCount,
                           @NotNull @Positive Long dailyWage, @NotBlank @Size(max = 255) String siteAddress) {}
