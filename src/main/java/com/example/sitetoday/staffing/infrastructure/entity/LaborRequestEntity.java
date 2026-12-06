package com.example.sitetoday.staffing.infrastructure.entity;

import com.example.sitetoday.staffing.domain.LaborRequest;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "labor_requests")
public class LaborRequestEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID officeId;
    private UUID employerId;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String workDescription;
    private int workerCount;
    private long dailyWage;

    private String siteAddress;

    protected LaborRequestEntity() {}

    public LaborRequestEntity(LaborRequest request) {
        officeId = request.officeId();
        employerId = request.employerId();
        startsAt = request.startsAt();
        endsAt = request.endsAt();
        workDescription = request.workDescription();
        workerCount = request.workerCount();
        dailyWage = request.dailyWage();
        siteAddress = request.siteAddress();
    }

    public LaborRequest toDomain() {
        return new LaborRequest(id, officeId, employerId, startsAt, endsAt, workDescription,
                workerCount, dailyWage, siteAddress);
    }

    public UUID id() {
        return id;
    }
}
