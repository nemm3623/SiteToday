package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.infrastructure.entity.OfficeApplicationEntity;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import com.example.sitetoday.staffing.domain.*;
import com.example.sitetoday.staffing.domain.repository.OfficeApplicationRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class OfficeApplicationRepositoryImpl implements OfficeApplicationRepository {
    private final OfficeApplicationJpaRepository applications;
    private final EntityManager entities;

    public void insert(OfficeApplication application) {
        try {
            entities.persist(new OfficeApplicationEntity(application));
            entities.flush();
        } catch (ConstraintViolationException violation) {
            if (violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(StaffingErrorCode.APPLICATION_CONFLICT, violation);
            }
            throw violation;
        }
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
