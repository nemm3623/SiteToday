package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.domain.OfficeApplication;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "office_applications")
class OfficeApplicationEntity {
    @Id private UUID memberId;
    private String officeName;
    private String businessNumber;
    private String contact;
    private String status;

    protected OfficeApplicationEntity() {}

    OfficeApplicationEntity(OfficeApplication application) {
        memberId = application.memberId();
        officeName = application.officeName();
        businessNumber = application.businessNumber();
        contact = application.contact();
        status = application.status();
    }

    OfficeApplication toDomain() {
        return new OfficeApplication(memberId, officeName, businessNumber, contact, status);
    }
}
