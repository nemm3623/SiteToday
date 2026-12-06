package com.example.sitetoday.staffing.application.command;

import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.common.exception.CommonErrorCode;
import java.time.LocalDateTime;
import java.util.UUID;

public record RegisterLaborRequestCommand(
        UUID employerId, UUID officeId, LocalDateTime startsAt, LocalDateTime endsAt,
        String workDescription, int workerCount, long dailyWage, String siteAddress) {
    public RegisterLaborRequestCommand {
        if (siteAddress == null || siteAddress.isBlank() || siteAddress.length() > 255) {
            throw new BusinessException(CommonErrorCode.INVALID_REQUEST);
        }
        siteAddress = siteAddress.strip();
    }
}
