package com.egfs.erp.organization.service;

import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.dto.BusinessGroupForm;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.service.AuditService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BusinessGroupService {

    private final BusinessGroupRepository groupRepository;
    private final AccountRepository accountRepository;
    private final AuditService auditService;

    public BusinessGroupService(BusinessGroupRepository groupRepository, AccountRepository accountRepository,
                                AuditService auditService) {
        this.groupRepository = groupRepository;
        this.accountRepository = accountRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public GroupSelection select(Long requestedGroupId) {
        List<BusinessGroup> groups = groupRepository.findAllByOrderByNameAsc();
        BusinessGroup selected = null;
        if (requestedGroupId != null) {
            selected = groups.stream()
                    .filter(group -> group.getId().equals(requestedGroupId))
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Business group not found"));
        } else if (groups.size() == 1) {
            selected = groups.getFirst();
        }
        return new GroupSelection(groups, selected);
    }

    @PreAuthorize("hasAuthority('GROUP_WRITE')")
    @Transactional(readOnly = true)
    public List<BusinessGroupSummary> managedGroups(String query) {
        String text = query == null ? "" : query.trim();
        List<BusinessGroup> groups = text.isEmpty()
                ? groupRepository.findAllByOrderByNameAsc()
                : groupRepository.findByCodeContainingIgnoreCaseOrNameContainingIgnoreCaseOrderByNameAsc(text, text);
        return groups.stream()
                .map(group -> new BusinessGroupSummary(group, accountRepository.countByGroupId(group.getId())))
                .toList();
    }

    @PreAuthorize("hasAuthority('GROUP_WRITE')")
    @Transactional(readOnly = true)
    public BusinessGroupForm formFor(long groupId) {
        BusinessGroup group = requiredGroup(groupId);
        BusinessGroupForm form = new BusinessGroupForm(group.getCode(), group.getName(), group.getBaseCurrency());
        form.setLegacyGroupId(group.getLegacyGroupId());
        form.setSubName(group.getSubName());
        form.setAddress1(group.getAddress1());
        form.setAddress2(group.getAddress2());
        form.setEmailAddress(group.getEmailAddress());
        form.setPhone(group.getPhone());
        form.setFax(group.getFax());
        form.setPoBox(group.getPoBox());
        form.setPeriodDescription(group.getPeriodDescription());
        form.setPeriodStartingDate(group.getPeriodStartingDate());
        form.setPeriodEndingDate(group.getPeriodEndingDate());
        form.setVatId(group.getVatId());
        form.setPayrollId(group.getPayrollId());
        form.setDefaultCurrency(group.getDefaultCurrency());
        form.setVatPercent(group.getVatPercent());
        form.setItDeductAmount(group.getItDeductAmount());
        form.setItFileNo(group.getItFileNo());
        form.setTaxDepartment(group.getTaxDepartment());
        return form;
    }

    @PreAuthorize("hasAuthority('GROUP_WRITE')")
    @Transactional
    public BusinessGroup create(BusinessGroupForm form) {
        String code = clean(form.getCode());
        String name = clean(form.getName());
        if (groupRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateGroupCodeException();
        }
        BusinessGroup group = new BusinessGroup(code, name, form.getBaseCurrency());
        applyGeneralSettings(group, form);
        try {
            groupRepository.saveAndFlush(group);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateGroupCodeException();
        }
        auditService.recordBusinessEvent("GROUP_CREATED", "groupId=" + group.getId() + "; code=" + group.getCode());
        return group;
    }

    @PreAuthorize("hasAuthority('GROUP_WRITE')")
    @Transactional
    public BusinessGroup update(long groupId, BusinessGroupForm form) {
        BusinessGroup group = requiredGroup(groupId);
        String code = clean(form.getCode());
        String name = clean(form.getName());
        if (groupRepository.existsByCodeIgnoreCaseAndIdNot(code, groupId)) {
            throw new DuplicateGroupCodeException();
        }
        String before = "code=" + group.getCode() + "; name=" + group.getName()
                + "; baseCurrency=" + group.getBaseCurrency();
        group.update(code, name, form.getBaseCurrency());
        applyGeneralSettings(group, form);
        try {
            groupRepository.saveAndFlush(group);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateGroupCodeException();
        }
        auditService.recordBusinessEvent("GROUP_UPDATED", "groupId=" + groupId + "; before={" + before
                + "}; after={code=" + group.getCode() + "; name=" + group.getName()
                + "; baseCurrency=" + group.getBaseCurrency() + "}");
        return group;
    }

    @PreAuthorize("hasAuthority('GROUP_WRITE')")
    @Transactional
    public void delete(long groupId) {
        BusinessGroup group = requiredGroup(groupId);
        if (accountRepository.countByGroupId(groupId) != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Business group contains accounts");
        }
        groupRepository.delete(group);
        groupRepository.flush();
        auditService.recordBusinessEvent("GROUP_DELETED", "groupId=" + groupId + "; code=" + group.getCode());
    }

    private BusinessGroup requiredGroup(long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Business group not found"));
    }

    private void applyGeneralSettings(BusinessGroup group, BusinessGroupForm form) {
        group.setLegacyGroupId(form.getLegacyGroupId());
        group.setSubName(clean(form.getSubName()));
        group.setAddress1(clean(form.getAddress1()));
        group.setAddress2(clean(form.getAddress2()));
        group.setEmailAddress(clean(form.getEmailAddress()));
        group.setPhone(clean(form.getPhone()));
        group.setFax(clean(form.getFax()));
        group.setPoBox(clean(form.getPoBox()));
        group.setPeriodDescription(clean(form.getPeriodDescription()));
        group.setPeriodStartingDate(form.getPeriodStartingDate());
        group.setPeriodEndingDate(form.getPeriodEndingDate());
        group.setVatId(form.getVatId());
        group.setPayrollId(form.getPayrollId());
        group.setDefaultCurrency(form.getDefaultCurrency());
        group.setVatPercent(form.getVatPercent());
        group.setItDeductAmount(form.getItDeductAmount());
        group.setItFileNo(clean(form.getItFileNo()));
        group.setTaxDepartment(clean(form.getTaxDepartment()));
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    public record GroupSelection(List<BusinessGroup> groups, BusinessGroup selectedGroup) {
    }

    public record BusinessGroupSummary(BusinessGroup group, long accountCount) {
    }

    public static class DuplicateGroupCodeException extends RuntimeException {
    }
}
