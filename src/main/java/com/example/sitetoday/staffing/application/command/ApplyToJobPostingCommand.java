package com.example.sitetoday.staffing.application.command;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import java.util.UUID;

public record ApplyToJobPostingCommand(UUID postingId, UUID workerId, ArrivalMethod arrivalMethod) {
    public ApplyToJobPostingCommand {
        if (postingId == null || workerId == null || arrivalMethod == null) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
    }
}
