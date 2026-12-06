package com.example.sitetoday.staffing.application.command;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;

public record PublishJobPostingCommand(UUID officeMemberId, UUID laborRequestId, LocalDateTime assignmentDeadline,
                                       String pickupAddress, LocalDateTime pickupAt) {
    public PublishJobPostingCommand {
        if (officeMemberId == null || laborRequestId == null || assignmentDeadline == null) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
    }
}
