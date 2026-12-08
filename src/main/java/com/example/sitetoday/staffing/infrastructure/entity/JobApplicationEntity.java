package com.example.sitetoday.staffing.infrastructure.entity;

import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import com.example.sitetoday.staffing.domain.JobApplication;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "job_applications")
public class JobApplicationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID postingId;
    private UUID workerId;
    @Enumerated(EnumType.STRING)
    private ArrivalMethod arrivalMethod;

    protected JobApplicationEntity() {}

    public JobApplicationEntity(JobApplication application) {
        postingId = application.postingId();
        workerId = application.workerId();
        arrivalMethod = application.arrivalMethod();
    }

    public UUID id() {
        return id;
    }
}
