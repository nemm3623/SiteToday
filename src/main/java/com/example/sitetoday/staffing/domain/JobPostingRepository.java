package com.example.sitetoday.staffing.domain;

import java.util.UUID;

public interface JobPostingRepository {
    UUID insert(JobPosting posting);
}
