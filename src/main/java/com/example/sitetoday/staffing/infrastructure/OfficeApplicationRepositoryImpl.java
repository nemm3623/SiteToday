package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.common.infrastructure.JpaInsert;
import com.example.sitetoday.staffing.domain.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class OfficeApplicationRepositoryImpl implements OfficeApplicationRepository {
    private final OfficeApplicationJpaRepository applications;
    private final JpaInsert inserts;

    public void insert(OfficeApplication application) {
        inserts.insert(new OfficeApplicationEntity(application), StaffingErrorCode.APPLICATION_CONFLICT);
    }

    public Optional<OfficeApplication> find(UUID memberId) {
        return applications.findById(memberId).map(OfficeApplicationEntity::toDomain);
    }

    public List<OfficeApplication> pending() {
        return applications.findByStatusOrderByOfficeNameAscMemberIdAsc("PENDING").stream()
                .map(OfficeApplicationEntity::toDomain).toList();
    }

    public boolean reviewPending(UUID memberId, String decision) {
        return applications.reviewPending(memberId, decision) == 1;
    }
}
