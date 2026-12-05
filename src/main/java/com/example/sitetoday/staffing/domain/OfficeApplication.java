package com.example.sitetoday.staffing.domain;

import java.util.UUID;

public record OfficeApplication(UUID memberId, String officeName, String businessNumber, String contact, String status) {}
