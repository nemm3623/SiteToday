package com.example.sitetoday.staffing.presentation.dto;

import com.example.sitetoday.staffing.application.command.RegisterLaborRequestCommand;
import java.time.LocalDateTime;
import java.util.UUID;
import jakarta.validation.constraints.*;

public record RegisterLaborRequest(@NotNull LocalDateTime startsAt, @NotNull LocalDateTime endsAt,
                           @NotBlank String workDescription, @NotNull @Positive Integer workerCount,
                           @NotNull @Positive Long dailyWage, @NotBlank @Size(max = 255) String siteAddress) {
    public RegisterLaborRequestCommand toCommand(UUID employerId, UUID officeId) {
        return new RegisterLaborRequestCommand(employerId, officeId, startsAt, endsAt, workDescription, workerCount, dailyWage, siteAddress);
    }
}
