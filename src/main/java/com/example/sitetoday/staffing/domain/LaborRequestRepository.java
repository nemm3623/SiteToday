package com.example.sitetoday.staffing.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LaborRequestRepository {
    List<LaborRequest> findAllReceivedBy(UUID officeMemberId);
    Optional<LaborRequest> findReceivedBy(UUID requestId, UUID officeMemberId);
    void save(LaborRequest request);
}
