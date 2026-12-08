package com.example.sitetoday.staffing.domain.repository;

import com.example.sitetoday.staffing.domain.Office;
import com.example.sitetoday.staffing.domain.OfficeApplication;
import java.util.List;
import java.util.UUID;

public interface OfficeRepository {
    void createApproved(OfficeApplication application);
    List<Office> findAll();
    boolean exists(UUID id);
}
