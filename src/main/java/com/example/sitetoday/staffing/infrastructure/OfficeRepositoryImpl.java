package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.staffing.domain.Office;
import com.example.sitetoday.staffing.domain.repository.OfficeRepository;
import com.example.sitetoday.staffing.domain.OfficeApplication;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.infrastructure.entity.OfficeEntity;
import jakarta.persistence.EntityManager;
import org.hibernate.exception.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@RequiredArgsConstructor
@Repository
class OfficeRepositoryImpl implements OfficeRepository {
    private final OfficeJpaRepository offices;

    private final EntityManager entities;

    public void createApproved(OfficeApplication application) {
        try {
            entities.persist(new OfficeEntity(application));
            entities.flush();
        } catch (ConstraintViolationException violation) {
            if (violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(StaffingErrorCode.APPLICATION_CONFLICT, violation);
            }
            throw violation;
        }
    }

    public List<Office> findAll() {
        return offices.findAllByOrderByNameAscIdAsc().stream().map(OfficeEntity::toDomain).toList();
    }

    public boolean exists(UUID id) {
        return offices.existsById(id);
    }
}
