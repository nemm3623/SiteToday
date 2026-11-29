package com.example.sitetoday.staffing.presentation.dto;

import jakarta.validation.constraints.*;

public record SubmitOfficeApplicationRequest(@NotBlank @Size(max = 100) String officeName,
                  @NotNull @Pattern(regexp = "[0-9]{10}") String businessNumber,
                  @NotBlank @Pattern(regexp = "[0-9+() -]{7,24}") String contact) {}
