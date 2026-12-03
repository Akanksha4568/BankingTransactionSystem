
package com.banking.controller;

import com.banking.dto.response.AdminApplicationResponse;
import com.banking.service.AccountApplicationService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/applications")
public class AdminApplicationController {

    private final AccountApplicationService applicationService;

    public AdminApplicationController(
            AccountApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    public List<AdminApplicationResponse> getAllApplications() {
        return applicationService.getAllApplicationsForAdmin();
    }
}
