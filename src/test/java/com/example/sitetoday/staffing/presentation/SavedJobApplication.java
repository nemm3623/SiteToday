package com.example.sitetoday.staffing.presentation;

import java.util.UUID;

record SavedJobApplication(UUID id, UUID postingId, String arrivalMethod) {
}
