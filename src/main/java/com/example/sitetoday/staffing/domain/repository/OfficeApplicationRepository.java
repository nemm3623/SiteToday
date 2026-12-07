package com.example.sitetoday.staffing.domain.repository;

import com.example.sitetoday.staffing.domain.OfficeApplication;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OfficeApplicationRepository {
    void insert(OfficeApplication application);
    Optional<OfficeApplication> find(UUID memberId);
    List<OfficeApplication> pending();
    boolean reviewPending(UUID memberId, String decision);
}
