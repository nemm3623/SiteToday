package com.example.sitetoday.staffing.presentation;

import java.time.LocalDateTime;
import java.util.UUID;

record SavedLaborRequest(UUID id, UUID employerId, UUID officeId, LocalDateTime startsAt, LocalDateTime endsAt,
                         String description, int workerCount, long dailyWage, String siteAddress) {
}
