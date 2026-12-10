package com.egfs.erp.accounting.web;

import com.egfs.erp.accounting.dto.AccountSearchCriteria;
import com.egfs.erp.accounting.dto.AccountSearchField;
import com.egfs.erp.accounting.dto.AccountSort;
import com.egfs.erp.accounting.dto.AccountSuggestion;
import com.egfs.erp.accounting.dto.AccountView;
import com.egfs.erp.accounting.service.AccountSearchService;
import com.egfs.erp.organization.service.BusinessGroupService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

@Controller
@RequestMapping("/accounts")
@Validated
public class AccountSearchController {

    private final AccountSearchService accountSearchService;
    private final BusinessGroupService groupService;

    public AccountSearchController(AccountSearchService accountSearchService, BusinessGroupService groupService) {
        this.accountSearchService = accountSearchService;
        this.groupService = groupService;
    }

    @GetMapping("/suggestions")
    @ResponseBody
    public List<AccountSuggestion> suggestions(@RequestParam Long groupId,
                                               @RequestParam(defaultValue = "") @Size(max = 100) String query,
                                               @RequestParam(defaultValue = "NAME") AccountSearchField field) {
        if (query.isBlank()) {
            return List.of();
        }
        groupService.select(groupId);
        return accountSearchService.search(new AccountSearchCriteria(groupId, query.trim(), field,
                        false, 0, 8, AccountSort.ACCOUNT_NUMBER, Sort.Direction.ASC))
                .map(account -> new AccountSuggestion(account.accountNumber(), account.name(), account.englishName()))
                .getContent();
    }

    @GetMapping
    public String search(
            @RequestParam(required = false) Long groupId,
            @RequestParam(defaultValue = "") @Size(max = 100) String query,
            @RequestParam(defaultValue = "NAME") AccountSearchField field,
            @RequestParam(defaultValue = "false") boolean activeOnly,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "ACCOUNT_NUMBER") AccountSort sort,
            @RequestParam(defaultValue = "ASC") Sort.Direction direction,
            Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        Page<AccountView> results = Page.empty(PageRequest.of(page, size));
        if (selection.selectedGroup() != null) {
            results = accountSearchService.search(new AccountSearchCriteria(
                    selection.selectedGroup().getId(), query.trim(), field, activeOnly, page, size, sort, direction));
        }
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("query", query);
        model.addAttribute("field", field);
        model.addAttribute("activeOnly", activeOnly);
        model.addAttribute("size", size);
        model.addAttribute("sort", sort);
        model.addAttribute("direction", direction);
        model.addAttribute("results", results);
        model.addAttribute("fields", AccountSearchField.values());
        model.addAttribute("sorts", AccountSort.values());
        return "accounting/accounts/search";
    }
}
