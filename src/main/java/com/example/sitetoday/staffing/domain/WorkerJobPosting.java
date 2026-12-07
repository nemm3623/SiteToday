package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import com.example.sitetoday.common.exception.BusinessException;
import java.time.LocalDateTime;
import java.util.UUID;

public record WorkerJobPosting(
        UUID postingId,
        String officeName,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        String workDescription,
        int workerCount,
        long dailyWage,
        String siteAddress,
        LocalDateTime assignmentDeadline,
        String pickupAddress,
        LocalDateTime pickupAt
) {
    public void validateApplication(ArrivalMethod arrivalMethod, LocalDateTime now) {
        if (!now.isBefore(assignmentDeadline)) {
            throw new BusinessException(StaffingErrorCode.JOB_POSTING_APPLICATION_CLOSED);
        }
        if (arrivalMethod == ArrivalMethod.PICKUP && pickupAt == null) {
            throw new BusinessException(StaffingErrorCode.JOB_POSTING_PICKUP_UNAVAILABLE);
        }
    }
}
