package com.example.sitetoday.staffing.presentation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record PublishJobPostingRequest(@NotNull LocalDateTime assignmentDeadline,
                                       @Size(max = 255) String pickupAddress, LocalDateTime pickupAt) {}
