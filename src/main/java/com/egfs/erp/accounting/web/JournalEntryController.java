package com.egfs.erp.accounting.web;

import com.egfs.erp.accounting.domain.JournalEntry;
import com.egfs.erp.accounting.dto.JournalEntryForm;
import com.egfs.erp.accounting.service.JournalEntryService;
import com.egfs.erp.organization.service.BusinessGroupService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Controller
@RequestMapping("/journals")
public class JournalEntryController {

    private final JournalEntryService journalService;
    private final BusinessGroupService groupService;

    public JournalEntryController(JournalEntryService journalService, BusinessGroupService groupService) {
        this.journalService = journalService;
        this.groupService = groupService;
    }

    @GetMapping
    public String list(Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(null);
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("journals", List.of());
        return "accounting/journals/list";
    }

    @GetMapping("/{groupId:\\d+}")
    public String list(@PathVariable long groupId, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        List<JournalEntry> journals = selection.selectedGroup() != null ? journalService.list(groupId) : List.of();
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("journals", journals);
        return "accounting/journals/list";
    }

    @GetMapping("/{groupId:\\d+}/new")
    public String create(@PathVariable long groupId, Model model) {
        JournalEntryForm form = new JournalEntryForm();
        form.setEntryDate(LocalDate.now());
        form.setEntryTime(LocalTime.now().truncatedTo(ChronoUnit.MILLIS));
        form.setExchangeRate(BigDecimal.ONE);
        form.getLines().add(new com.egfs.erp.accounting.dto.JournalEntryLineForm());
        model.addAttribute("journalForm", form);
        return formView(groupId, null, model);
    }

    @PostMapping("/{groupId:\\d+}")
    public String create(@PathVariable long groupId,
                         @Valid @ModelAttribute("journalForm") JournalEntryForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes, Authentication authentication) {
        if (!bindingResult.hasErrors()) {
            try {
                long journalNumber = journalService.create(groupId, form, authentication.getName());
                redirectAttributes.addFlashAttribute("success", "journal.created");
                return "redirect:/journals/" + groupId + "/" + journalNumber;
            } catch (JournalEntryService.JournalValidationException exception) {
                applyError(bindingResult, exception);
            }
        }
        return formView(groupId, null, model);
    }

    @GetMapping("/{groupId:\\d+}/{journalNumber:\\d+}")
    public String details(@PathVariable long groupId, @PathVariable long journalNumber, Model model,
                          RedirectAttributes redirectAttributes) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        JournalEntry journal = journalService.find(groupId, journalNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Journal not found"));
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("journal", journal);
        return "accounting/journals/details";
    }

    @GetMapping("/{groupId:\\d+}/{journalNumber:\\d+}/edit")
    public String edit(@PathVariable long groupId, @PathVariable long journalNumber, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        JournalEntry entry = journalService.find(groupId, journalNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Journal not found"));
        if (entry.getStatus() != JournalEntry.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending journals can be edited");
        }
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("journalForm", journalService.formFor(groupId, journalNumber));
        return formView(groupId, journalNumber, model);
    }

    @PostMapping("/{groupId:\\d+}/{journalNumber:\\d+}")
    public String update(@PathVariable long groupId, @PathVariable long journalNumber,
                         @Valid @ModelAttribute("journalForm") JournalEntryForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                journalService.update(groupId, journalNumber, form);
                redirectAttributes.addFlashAttribute("success", "journal.updated");
                return "redirect:/journals/" + groupId + "/" + parseNumber(form.getJournalNumber());
            } catch (JournalEntryService.JournalValidationException exception) {
                applyError(bindingResult, exception);
            }
        }
        return formView(groupId, journalNumber, model);
    }

    @PostMapping("/{groupId:\\d+}/{journalNumber:\\d+}/delete")
    public String delete(@PathVariable long groupId, @PathVariable long journalNumber,
                         RedirectAttributes redirectAttributes) {
        journalService.delete(groupId, journalNumber);
        redirectAttributes.addFlashAttribute("success", "journal.deleted");
        return "redirect:/journals/" + groupId;
    }

    @PostMapping("/{groupId:\\d+}/{journalNumber:\\d+}/post")
    public String post(@PathVariable long groupId, @PathVariable long journalNumber,
                       RedirectAttributes redirectAttributes) {
        journalService.post(groupId, journalNumber);
        redirectAttributes.addFlashAttribute("success", "journal.posted");
        return "redirect:/journals/" + groupId + "/" + journalNumber;
    }

    private String formView(long groupId, Long journalNumber, Model model) {
        BusinessGroupService.GroupSelection selection = groupService.select(groupId);
        model.addAttribute("groups", selection.groups());
        model.addAttribute("selectedGroup", selection.selectedGroup());
        model.addAttribute("editing", journalNumber != null);
        model.addAttribute("formAction", journalNumber == null
                ? "/journals/" + groupId : "/journals/" + groupId + "/" + journalNumber);
        model.addAttribute("suggestionsUrl", "/accounts/suggestions?groupId=" + groupId + "&field=ACCOUNT_NUMBER&query=");
        return "accounting/journals/form";
    }

    private void applyError(BindingResult bindingResult, JournalEntryService.JournalValidationException exception) {
        if (exception.getField() != null) {
            bindingResult.rejectValue(exception.getField(), exception.getMessageKey());
        } else {
            bindingResult.reject(exception.getMessageKey());
        }
    }

    private long parseNumber(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid journal number");
        }
    }
}
