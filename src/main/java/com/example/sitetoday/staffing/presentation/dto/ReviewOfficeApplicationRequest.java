package com.example.sitetoday.staffing.presentation.dto;

import com.example.sitetoday.staffing.application.OfficeApplicationService;
import jakarta.validation.constraints.*;

public record ReviewOfficeApplicationRequest(@NotNull OfficeApplicationService.Decision decision) {}
