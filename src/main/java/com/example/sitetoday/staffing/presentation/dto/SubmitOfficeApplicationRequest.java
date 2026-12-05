package com.example.sitetoday.staffing.presentation.dto;

import jakarta.validation.constraints.*;

public record SubmitOfficeApplicationRequest(@NotBlank @Size(max = 100) String officeName,
                  @NotNull @Pattern(regexp = "[0-9]{10}") String businessNumber,
                  @NotNull @Size(max = 24) @Pattern(regexp = "(?:[+() -]*[0-9]){7,}[+() -]*") String contact) {}
