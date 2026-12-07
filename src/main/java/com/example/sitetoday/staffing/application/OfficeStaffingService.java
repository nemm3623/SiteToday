package com.example.sitetoday.staffing.application;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.application.command.PublishJobPostingCommand;
import com.example.sitetoday.staffing.application.result.PublishJobPostingResult;
import com.example.sitetoday.staffing.application.result.ReceivedLaborRequestResult;
import com.example.sitetoday.staffing.domain.JobPosting;
import com.example.sitetoday.staffing.domain.repository.JobPostingRepository;
import com.example.sitetoday.staffing.domain.LaborRequest;
import com.example.sitetoday.staffing.domain.repository.LaborRequestRepository;
import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OfficeStaffingService {
    private final LaborRequestRepository requests;
    private final JobPostingRepository postings;

    public List<ReceivedLaborRequestResult> list(UUID officeMemberId) {
        return requests.findAllReceivedBy(officeMemberId).stream().map(ReceivedLaborRequestResult::from).toList();
    }

    public ReceivedLaborRequestResult detail(UUID officeMemberId, UUID requestId) {
        return ReceivedLaborRequestResult.from(receivedRequest(officeMemberId, requestId));
    }

    @Transactional
    public PublishJobPostingResult publish(PublishJobPostingCommand command) {
        LaborRequest request = receivedRequest(command.officeMemberId(), command.laborRequestId());
        JobPosting posting = JobPosting.publish(request, command.assignmentDeadline(), command.pickupAddress(),
                command.pickupAt());
        return new PublishJobPostingResult(postings.insert(posting));
    }

    private LaborRequest receivedRequest(UUID officeMemberId, UUID requestId) {
        return requests.findReceivedBy(requestId, officeMemberId)
                .orElseThrow(() -> new BusinessException(StaffingErrorCode.LABOR_REQUEST_NOT_FOUND));
    }
}
