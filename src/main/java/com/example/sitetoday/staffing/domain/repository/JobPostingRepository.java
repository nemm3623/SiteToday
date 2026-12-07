package com.example.sitetoday.staffing.domain.repository;

import com.example.sitetoday.staffing.domain.JobPosting;
import java.util.UUID;

public interface JobPostingRepository {
    UUID insert(JobPosting posting);
}
