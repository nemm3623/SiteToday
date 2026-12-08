package com.example.sitetoday.staffing.domain.repository;

import com.example.sitetoday.staffing.domain.LaborRequest;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LaborRequestRepository {
    List<LaborRequest> findAllReceivedBy(UUID officeMemberId);
    Optional<LaborRequest> findReceivedBy(UUID requestId, UUID officeMemberId);
    UUID insert(LaborRequest request);
}
