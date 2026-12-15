package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public record JobPosting(UUID laborRequestId, LocalDateTime assignmentDeadline,
                         String pickupAddress, LocalDateTime pickupAt) {
    public JobPosting {
        assignmentDeadline = assignmentDeadline == null ? null : assignmentDeadline.truncatedTo(ChronoUnit.MICROS);
        pickupAt = pickupAt == null ? null : pickupAt.truncatedTo(ChronoUnit.MICROS);
        if (laborRequestId == null || assignmentDeadline == null
                || (pickupAddress == null) != (pickupAt == null)
                || (pickupAddress != null && (pickupAddress.isBlank() || pickupAddress.length() > 255
                        || !pickupAt.isAfter(assignmentDeadline)))) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
    }

    public static JobPosting publish(LaborRequest request, LocalDateTime deadline, String pickupAddress,
                                     LocalDateTime pickupAt) {
        if (request.siteAddress() == null) {
            throw new BusinessException(StaffingErrorCode.LABOR_REQUEST_ADDRESS_REQUIRED);
        }
        JobPosting posting = new JobPosting(request.id(), deadline,
                pickupAddress == null ? null : pickupAddress.strip(), pickupAt);
        if (!posting.assignmentDeadline().isBefore(request.startsAt())
                || (posting.pickupAt() != null && !posting.pickupAt().isBefore(request.startsAt()))) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
        return posting;
    }
}
