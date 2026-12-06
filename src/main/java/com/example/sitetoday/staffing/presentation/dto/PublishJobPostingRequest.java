package com.example.sitetoday.staffing.presentation.dto;

import com.example.sitetoday.staffing.application.command.PublishJobPostingCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.UUID;

public record PublishJobPostingRequest(@NotNull LocalDateTime assignmentDeadline,
                                       @Size(max = 255) String pickupAddress, LocalDateTime pickupAt) {
    public PublishJobPostingCommand toCommand(UUID officeMemberId, UUID requestId) {
        return new PublishJobPostingCommand(officeMemberId, requestId, assignmentDeadline, pickupAddress, pickupAt);
    }
}
