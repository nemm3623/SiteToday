package com.example.sitetoday.staffing.infrastructure;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.domain.JobPosting;
import com.example.sitetoday.staffing.domain.repository.JobPostingRepository;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.staffing.infrastructure.entity.JobPostingEntity;
import com.example.sitetoday.staffing.domain.WorkerJobPosting;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
class JobPostingRepositoryImpl implements JobPostingRepository {
    private final JobPostingJpaRepository postings;

    @Override
    public List<WorkerJobPosting> findWorkerPostings(LocalDateTime from, LocalDateTime until) {
        return postings.findWorkerPostings(from, until);
    }

    @Override
    public Optional<WorkerJobPosting> findWorkerPosting(UUID postingId) {
        return postings.findWorkerPosting(postingId);
    }

    @Override
    public UUID insert(JobPosting posting) {
        try {
            return postings.saveAndFlush(new JobPostingEntity(posting)).id();
        } catch (DataIntegrityViolationException exception) {
            if (exception.getCause() instanceof ConstraintViolationException violation
                    && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                throw new BusinessException(StaffingErrorCode.JOB_POSTING_CONFLICT, exception);
            }
            throw exception;
        }
    }
}
