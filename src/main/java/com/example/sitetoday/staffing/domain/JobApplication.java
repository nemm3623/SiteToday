package com.example.sitetoday.staffing.domain;

import com.example.sitetoday.staffing.domain.enums.ArrivalMethod;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.util.UUID;

public record JobApplication(UUID postingId, UUID workerId, ArrivalMethod arrivalMethod) {
    public JobApplication {
        if (postingId == null || workerId == null || arrivalMethod == null) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
    }
}
