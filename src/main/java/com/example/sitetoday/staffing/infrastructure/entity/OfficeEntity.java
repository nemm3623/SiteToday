package com.example.sitetoday.staffing.infrastructure.entity;

import com.example.sitetoday.staffing.domain.Office;
import com.example.sitetoday.staffing.domain.OfficeApplication;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "offices")
public class OfficeEntity {
    @Id private UUID id;
    @Column(name = "member_id", nullable = false, unique = true)
    private UUID memberId;
    private String name;

    private String businessNumber;

    public OfficeEntity(OfficeApplication application) {
        id = UUID.randomUUID();
        memberId = application.memberId();
        name = application.officeName();
        businessNumber = application.businessNumber();
    }

    protected OfficeEntity() {}

    public Office toDomain() {
        return new Office(id, memberId, name);
    }
}
