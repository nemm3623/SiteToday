package com.example.sitetoday.staffing.infrastructure.entity;

import com.example.sitetoday.staffing.domain.JobPosting;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "job_postings")
public class JobPostingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID laborRequestId;
    private LocalDateTime assignmentDeadline;
    private String pickupAddress;
    private LocalDateTime pickupAt;

    protected JobPostingEntity() {}

    public JobPostingEntity(JobPosting posting) {
        laborRequestId = posting.laborRequestId();
        assignmentDeadline = posting.assignmentDeadline();
        pickupAddress = posting.pickupAddress();
        pickupAt = posting.pickupAt();
    }

    public UUID id() {
        return id;
    }
}
