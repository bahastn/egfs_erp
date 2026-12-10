package com.egfs.erp.accounting.web;

import com.egfs.erp.accounting.dto.AccountForm;
import com.egfs.erp.accounting.service.AccountManagementService;
import com.egfs.erp.organization.service.BusinessGroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/accounts")
public class AccountManagementController {

    private final AccountManagementService accountService;
    private final BusinessGroupService groupService;

    public AccountManagementController(AccountManagementService accountService, BusinessGroupService groupService) {
        this.accountService = accountService;
        this.groupService = groupService;
    }

    @GetMapping("/{groupId}/new")
    public String create(@PathVariable long groupId, @RequestParam(required = false) Long fatherNumber, Model model) {
        AccountForm form = new AccountForm();
        form.setFatherNumber(fatherNumber);
        model.addAttribute("accountForm", form);
        return formView(groupId, null, model);
    }

    @PostMapping("/{groupId}")
    public String create(@PathVariable long groupId,
                         @Valid @ModelAttribute("accountForm") AccountForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                long accountNumber = accountService.create(groupId, form);
                redirectAttributes.addFlashAttribute("success", "account.created");
                return "redirect:/accounts/" + groupId + "/" + accountNumber;
            } catch (AccountManagementService.AccountFormValidationException exception) {
                bindingResult.rejectValue(exception.getField(), exception.getMessageKey());
            }
        }
        return formView(groupId, null, model);
    }

    @GetMapping("/{groupId}/{accountNumber}/edit")
    public String edit(@PathVariable long groupId, @PathVariable long accountNumber, Model model) {
        groupService.select(groupId);
        model.addAttribute("accountForm", accountService.formFor(groupId, accountNumber));
        return formView(groupId, accountNumber, model);
    }

    @PostMapping("/{groupId}/{accountNumber}")
    public String update(@PathVariable long groupId, @PathVariable long accountNumber,
                         @Valid @ModelAttribute("accountForm") AccountForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                accountService.update(groupId, accountNumber, form);
                redirectAttributes.addFlashAttribute("success", "account.updated");
                return "redirect:/accounts/" + groupId + "/" + accountNumber;
            } catch (AccountManagementService.AccountFormValidationException exception) {
                bindingResult.rejectValue(exception.getField(), exception.getMessageKey());
            }
        }
        return formView(groupId, accountNumber, model);
    }

    @PostMapping("/{groupId}/{accountNumber}/delete")
    public String delete(@PathVariable long groupId, @PathVariable long accountNumber,
                         RedirectAttributes redirectAttributes) {
        groupService.select(groupId);
        try {
            accountService.delete(groupId, accountNumber);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.CONFLICT) {
                throw exception;
            }
            redirectAttributes.addFlashAttribute("error", "account.error.hasChildren");
            return "redirect:/accounts/" + groupId + "/" + accountNumber;
        }
        redirectAttributes.addFlashAttribute("success", "account.deleted");
        return "redirect:/accounts?groupId=" + groupId;
    }

    private String formView(long groupId, Long accountNumber, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("editing", accountNumber != null);
        model.addAttribute("formAction", accountNumber == null
                ? "/accounts/" + groupId : "/accounts/" + groupId + "/" + accountNumber);
        return "accounting/accounts/form";
    }
}
