package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;

public record JobPosting(UUID laborRequestId, LocalDateTime assignmentDeadline,
                         String pickupAddress, LocalDateTime pickupAt) {
    public JobPosting {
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
        if (deadline == null || !deadline.isBefore(request.startsAt())
                || (pickupAt != null && !pickupAt.isBefore(request.startsAt()))) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
        return new JobPosting(request.id(), deadline,
                pickupAddress == null ? null : pickupAddress.strip(), pickupAt);
    }
}
