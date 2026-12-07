package com.example.sitetoday.staffing.application;

import com.example.sitetoday.staffing.domain.enums.StaffingErrorCode;
import com.example.sitetoday.common.exception.BusinessException;
import com.example.sitetoday.staffing.application.command.RegisterLaborRequestCommand;
import com.example.sitetoday.staffing.application.result.OfficeSummaryResult;
import com.example.sitetoday.staffing.application.result.RegisterLaborRequestResult;
import com.example.sitetoday.staffing.domain.*;
import com.example.sitetoday.staffing.domain.repository.OfficeRepository;
import com.example.sitetoday.staffing.domain.repository.LaborRequestRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployerStaffingService {
    private final OfficeRepository offices;
    private final LaborRequestRepository requests;

    public EmployerStaffingService(OfficeRepository offices, LaborRequestRepository requests) {
        this.offices = offices;
        this.requests = requests;
    }

    @Transactional(readOnly = true)
    public List<OfficeSummaryResult> listOffices() {
        return offices.findAll().stream().map(office -> new OfficeSummaryResult(office.id(), office.name())).toList();
    }

    @Transactional
    public RegisterLaborRequestResult register(RegisterLaborRequestCommand command) {
        LaborRequest request = new LaborRequest(null, command.officeId(), command.employerId(), command.startsAt(),
                command.endsAt(), command.workDescription(), command.workerCount(), command.dailyWage(), command.siteAddress());
        if (!offices.exists(request.officeId())) {
            throw new BusinessException(StaffingErrorCode.OFFICE_NOT_FOUND);
        }
        return new RegisterLaborRequestResult(requests.insert(request));
    }
}
