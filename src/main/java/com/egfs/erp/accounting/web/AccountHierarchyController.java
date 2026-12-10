package com.egfs.erp.accounting.web;

import com.egfs.erp.accounting.dto.AccountHierarchyView;
import com.egfs.erp.accounting.service.AccountHierarchyService;
import com.egfs.erp.organization.service.BusinessGroupService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AccountHierarchyController {

    private final AccountHierarchyService hierarchyService;
    private final BusinessGroupService groupService;

    public AccountHierarchyController(AccountHierarchyService hierarchyService, BusinessGroupService groupService) {
        this.hierarchyService = hierarchyService;
        this.groupService = groupService;
    }

    @GetMapping("/accounts/tree")
    public String tree(@RequestParam(required = false) Long groupId, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        AccountHierarchyView hierarchy = selection.selectedGroup() == null ? AccountHierarchyView.empty()
                : hierarchyService.hierarchy(selection.selectedGroup().getId());
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("hierarchy", hierarchy);
        return "accounting/accounts/tree";
    }
}
