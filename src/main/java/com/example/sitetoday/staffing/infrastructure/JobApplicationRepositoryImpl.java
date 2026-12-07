package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.domain.JobApplication;
import com.example.sitetoday.staffing.domain.repository.JobApplicationRepository;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.staffing.infrastructure.entity.JobApplicationEntity;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JobApplicationRepositoryImpl implements JobApplicationRepository {
    private final JobApplicationJpaRepository applications;

    @Override
    public UUID insert(JobApplication application) {
        try {
            return applications.saveAndFlush(new JobApplicationEntity(application)).id();
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(StaffingErrorCode.JOB_APPLICATION_CONFLICT, exception);
            }
            throw exception;
        }
    }
}
