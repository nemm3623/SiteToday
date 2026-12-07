package com.example.sitetoday.staffing.domain.repository;

import com.example.sitetoday.staffing.domain.JobApplication;
import java.util.UUID;

public interface JobApplicationRepository {
    UUID insert(JobApplication application);
}
