package com.egfs.erp.shared.web;

import com.egfs.erp.accounting.service.AccountDashboardService;
import com.egfs.erp.organization.service.BusinessGroupService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class DashboardController {

    private final BusinessGroupService groupService;
    private final AccountDashboardService dashboardService;

    public DashboardController(BusinessGroupService groupService, AccountDashboardService dashboardService) {
        this.groupService = groupService;
        this.dashboardService = dashboardService;
    }

    @GetMapping("/")
    public String dashboard(@RequestParam(required = false) Long groupId, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        if (selection.selectedGroup() != null) {
            model.addAttribute("statistics", dashboardService.statistics(selection.selectedGroup().getId()));
        }
        return "dashboard";
    }
}
