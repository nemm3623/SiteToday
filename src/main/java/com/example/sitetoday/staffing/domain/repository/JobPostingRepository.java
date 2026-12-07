package com.example.sitetoday.staffing.domain.repository;

import com.example.sitetoday.staffing.domain.JobPosting;
import com.example.sitetoday.staffing.domain.WorkerJobPosting;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobPostingRepository {
    List<WorkerJobPosting> findWorkerPostings(LocalDateTime from, LocalDateTime until);

    Optional<WorkerJobPosting> findWorkerPosting(UUID postingId);

    UUID insert(JobPosting posting);
}
