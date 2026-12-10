package com.egfs.erp.accounting.web;

import com.egfs.erp.accounting.dto.AccountDetailsResult;
import com.egfs.erp.accounting.service.AccountDetailsService;
import com.egfs.erp.organization.service.BusinessGroupService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class AccountDetailsController {

    private final AccountDetailsService detailsService;
    private final BusinessGroupService groupService;

    public AccountDetailsController(AccountDetailsService detailsService, BusinessGroupService groupService) {
        this.detailsService = detailsService;
        this.groupService = groupService;
    }

    @GetMapping("/accounts/{groupId}/{accountNumber}")
    public String details(@PathVariable long groupId, @PathVariable long accountNumber, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        AccountDetailsResult details = detailsService.find(groupId, accountNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("details", details);
        model.addAttribute("account", details.account());
        return "accounting/accounts/details";
    }
}
