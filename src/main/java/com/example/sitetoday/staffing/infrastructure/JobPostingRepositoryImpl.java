package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.domain.JobPosting;
import com.example.sitetoday.staffing.domain.JobPostingRepository;
import com.example.sitetoday.staffing.domain.StaffingErrorCode;
import com.example.sitetoday.staffing.infrastructure.entity.JobPostingEntity;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JobPostingRepositoryImpl implements JobPostingRepository {
    private final EntityManager entities;

    @Override
    public void insert(JobPosting posting) {
        try {
            entities.persist(new JobPostingEntity(posting));
            entities.flush();
        } catch (ConstraintViolationException violation) {
            if (violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(StaffingErrorCode.JOB_POSTING_CONFLICT, violation);
            }
            throw violation;
        }
    }
}
