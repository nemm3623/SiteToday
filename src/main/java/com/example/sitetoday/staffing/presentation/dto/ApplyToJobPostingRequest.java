package com.example.sitetoday.staffing.presentation.dto;

import com.example.sitetoday.staffing.application.command.ApplyToJobPostingCommand;
import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ApplyToJobPostingRequest(@NotNull ArrivalMethod arrivalMethod) {
    public ApplyToJobPostingCommand toCommand(UUID postingId, UUID workerId) {
        return new ApplyToJobPostingCommand(postingId, workerId, arrivalMethod);
    }
}
