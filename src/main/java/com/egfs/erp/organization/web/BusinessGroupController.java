package com.egfs.erp.organization.web;

import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.dto.BusinessGroupForm;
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
@RequestMapping("/configuration")
public class BusinessGroupController {

    private final BusinessGroupService groupService;

    public BusinessGroupController(BusinessGroupService groupService) {
        this.groupService = groupService;
    }

    @GetMapping
    public String configuration() {
        return "redirect:/configuration/groups";
    }

    @GetMapping("/groups")
    public String list(@RequestParam(defaultValue = "") String query, Model model) {
        model.addAttribute("groups", groupService.managedGroups(query));
        model.addAttribute("query", query);
        return "configuration/groups/list";
    }

    @GetMapping("/groups/new")
    public String create(Model model) {
        model.addAttribute("groupForm", new BusinessGroupForm());
        model.addAttribute("editing", false);
        model.addAttribute("formAction", "/configuration/groups");
        return "configuration/groups/form";
    }

    @PostMapping("/groups")
    public String create(@Valid @ModelAttribute("groupForm") BusinessGroupForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                BusinessGroup group = groupService.create(form);
                redirectAttributes.addFlashAttribute("success", "group.created");
                return "redirect:/?groupId=" + group.getId();
            } catch (BusinessGroupService.DuplicateGroupCodeException exception) {
                bindingResult.rejectValue("code", "group.error.duplicate");
            }
        }
        model.addAttribute("editing", false);
        model.addAttribute("formAction", "/configuration/groups");
        return "configuration/groups/form";
    }

    @GetMapping("/groups/{groupId}/edit")
    public String edit(@PathVariable long groupId, Model model) {
        model.addAttribute("groupForm", groupService.formFor(groupId));
        model.addAttribute("editing", true);
        model.addAttribute("groupId", groupId);
        model.addAttribute("formAction", "/configuration/groups/" + groupId);
        return "configuration/groups/form";
    }

    @PostMapping("/groups/{groupId}")
    public String update(@PathVariable long groupId,
                         @Valid @ModelAttribute("groupForm") BusinessGroupForm form, BindingResult bindingResult,
                         Model model, RedirectAttributes redirectAttributes) {
        if (!bindingResult.hasErrors()) {
            try {
                groupService.update(groupId, form);
                redirectAttributes.addFlashAttribute("success", "group.updated");
                return "redirect:/configuration/groups";
            } catch (BusinessGroupService.DuplicateGroupCodeException exception) {
                bindingResult.rejectValue("code", "group.error.duplicate");
            }
        }
        model.addAttribute("editing", true);
        model.addAttribute("groupId", groupId);
        model.addAttribute("formAction", "/configuration/groups/" + groupId);
        return "configuration/groups/form";
    }

    @PostMapping("/groups/{groupId}/delete")
    public String delete(@PathVariable long groupId, RedirectAttributes redirectAttributes) {
        try {
            groupService.delete(groupId);
            redirectAttributes.addFlashAttribute("success", "group.deleted");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode() != HttpStatus.CONFLICT) {
                throw exception;
            }
            redirectAttributes.addFlashAttribute("error", "group.error.notEmpty");
        }
        return "redirect:/configuration/groups";
    }
}
