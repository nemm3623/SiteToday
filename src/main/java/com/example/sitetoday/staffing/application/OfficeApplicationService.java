package com.example.sitetoday.staffing.application;

import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.account.domain.MemberRepository;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.domain.*;
import com.example.sitetoday.staffing.domain.repository.OfficeApplicationRepository;
import com.example.sitetoday.staffing.domain.repository.OfficeRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OfficeApplicationService {
    private final OfficeApplicationRepository applications;
    private final MemberRepository members;
    private final OfficeRepository offices;

    public enum Decision { APPROVED, REJECTED }

    @Transactional
    public void submit(UUID member, String name, String number, String contact) {
        applications.insert(new OfficeApplication(member, name.strip(), number, contact.strip(), "PENDING"));
    }

    public OfficeApplication lookup(UUID member) {
        return applications.find(member).orElseThrow(() -> new BusinessException(StaffingErrorCode.APPLICATION_NOT_FOUND));
    }

    public List<OfficeApplication> pending() {
        return applications.pending();
    }

    @Transactional
    public void review(UUID member, Decision decision) {
        OfficeApplication application = lookup(member);
        if (!applications.reviewPending(member, decision.name())) {
            throw new BusinessException(StaffingErrorCode.APPLICATION_CONFLICT);
        }
        if (decision == Decision.APPROVED) {
            if (!members.approveOfficeApplicant(member)) {
                throw new BusinessException(StaffingErrorCode.APPLICATION_CONFLICT);
            }
            offices.createApproved(application);
        }
    }
}
