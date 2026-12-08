package com.example.sitetoday.staffing.application;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.application.command.ApplyToJobPostingCommand;
import com.example.sitetoday.staffing.application.result.ApplyToJobPostingResult;
import com.example.sitetoday.staffing.application.result.WorkerJobPostingResult;
import com.example.sitetoday.staffing.domain.JobApplication;
import com.example.sitetoday.staffing.domain.repository.JobApplicationRepository;
import com.example.sitetoday.staffing.domain.repository.JobPostingRepository;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.staffing.domain.WorkerJobPosting;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkerStaffingService {
    private static final ZoneId WORK_ZONE = ZoneId.of("Asia/Seoul");

    private final JobPostingRepository postings;
    private final JobApplicationRepository applications;

    @Transactional(readOnly = true)
    public List<WorkerJobPostingResult> list(LocalDate date) {
        return postings.findWorkerPostings(date.atStartOfDay(), date.plusDays(1).atStartOfDay())
                .stream().map(WorkerJobPostingResult::from).toList();
    }

    @Transactional(readOnly = true)
    public WorkerJobPostingResult detail(UUID postingId) {
        return WorkerJobPostingResult.from(findPosting(postingId));
    }

    @Transactional
    public ApplyToJobPostingResult apply(ApplyToJobPostingCommand command) {
        WorkerJobPosting posting = findPosting(command.postingId());
        posting.validateApplication(command.arrivalMethod(), LocalDateTime.now(WORK_ZONE));
        UUID applicationId = applications.insert(
                new JobApplication(command.postingId(), command.workerId(), command.arrivalMethod()));
        return new ApplyToJobPostingResult(applicationId);
    }

    private WorkerJobPosting findPosting(UUID postingId) {
        return postings.findWorkerPosting(postingId)
                .orElseThrow(() -> new BusinessException(StaffingErrorCode.JOB_POSTING_NOT_FOUND));
    }
}
