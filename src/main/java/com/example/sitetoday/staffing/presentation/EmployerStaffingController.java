package com.example.sitetoday.staffing.presentation;

import com.example.sitetoday.staffing.application.EmployerStaffingService;
import com.example.sitetoday.staffing.application.RegisterLaborRequestCommand;
import com.example.sitetoday.staffing.presentation.dto.OfficeSummaryResponse;
import com.example.sitetoday.staffing.presentation.dto.RegisterLaborRequest;
import com.example.sitetoday.staffing.presentation.dto.RegisterLaborResponse;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/offices")
class EmployerStaffingController {
    private final EmployerStaffingService service;

    EmployerStaffingController(EmployerStaffingService service) {
        this.service = service;
    }

    @GetMapping
    List<OfficeSummaryResponse> offices() {
        return service.listOffices().stream()
                .map(result -> new OfficeSummaryResponse(result.officeId(), result.name()))
                .toList();
    }

    @PostMapping("/{officeId}/labor-requests")
    @ResponseStatus(HttpStatus.CREATED)
    RegisterLaborResponse register(@PathVariable UUID officeId, @Valid @RequestBody RegisterLaborRequest body, Principal user) {
        RegisterLaborRequestCommand command = new RegisterLaborRequestCommand(UUID.fromString(user.getName()), officeId,
                body.startsAt(), body.endsAt(), body.workDescription(), body.workerCount(), body.dailyWage(), body.siteAddress());
        return new RegisterLaborResponse(service.register(command).requestId());
    }
}
