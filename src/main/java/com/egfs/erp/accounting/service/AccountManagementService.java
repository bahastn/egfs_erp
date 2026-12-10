package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountForm;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.repository.BusinessGroupRepository;
import com.egfs.erp.security.service.AuditService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.Set;

@Service
public class AccountManagementService {

    private final AccountRepository accountRepository;
    private final BusinessGroupRepository groupRepository;
    private final AuditService auditService;

    public AccountManagementService(AccountRepository accountRepository, BusinessGroupRepository groupRepository,
                                    AuditService auditService) {
        this.accountRepository = accountRepository;
        this.groupRepository = groupRepository;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional(readOnly = true)
    public AccountForm formFor(long groupId, long accountNumber) {
        Account account = requiredAccount(groupId, accountNumber);
        AccountForm form = new AccountForm();
        form.setAccountNumber(account.getAccountNumber());
        form.setName(account.getName());
        form.setCleanName(account.getCleanName());
        form.setEnglishName(account.getEnglishName());
        form.setEnglishCleanName(account.getEnglishCleanName());
        form.setAddress1(account.getAddress1());
        form.setAddress2(account.getAddress2());
        form.setHomePhone(account.getHomePhone());
        form.setWorkPhone(account.getWorkPhone());
        form.setFaxPhone(account.getFaxPhone());
        form.setSolarPhone(account.getSolarPhone());
        form.setWorkVatNumber(account.getWorkVatNumber());
        form.setBranch(account.getBranch());
        form.setAccountType(account.getAccountType());
        form.setCurrency(account.getCurrency());
        form.setActive(account.getActive());
        form.setFatherNumber(account.getFatherNumber());
        form.setDetailAccount(account.getDetailAccount());
        form.setChildCount(account.getChildCount());
        form.setViewLevel(account.getViewLevel());
        form.setInitialBalance(account.getInitialBalance());
        form.setAccountCurrencyInitialBalance(account.getAccountCurrencyInitialBalance());
        form.setEstimatedBalance(account.getEstimatedBalance());
        form.setAccountCurrencyEstimatedBalance(account.getAccountCurrencyEstimatedBalance());
        form.setRemark(account.getRemark());
        return form;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public long create(long groupId, AccountForm form) {
        requireGroup(groupId);
        validate(groupId, form, null);
        Account account = new Account(groupId, form.getAccountNumber(), clean(form.getName()));
        apply(account, form);
        try {
            accountRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new AccountFormValidationException("accountNumber", "account.error.duplicate");
        }
        auditService.recordBusinessEvent("ACCOUNT_CREATED", summary(groupId, account));
        return account.getAccountNumber();
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public long update(long groupId, long accountNumber, AccountForm form) {
        Account account = requiredAccount(groupId, accountNumber);
        validate(groupId, form, accountNumber);
        String before = summary(groupId, account);
        apply(account, form);
        accountRepository.saveAndFlush(account);
        auditService.recordBusinessEvent("ACCOUNT_UPDATED", "before={" + before + "}; after={"
                + summary(groupId, account) + "}");
        return account.getAccountNumber();
    }

    @PreAuthorize("hasAuthority('ACCOUNT_WRITE')")
    @Transactional
    public void delete(long groupId, long accountNumber) {
        Account account = requiredAccount(groupId, accountNumber);
        if (!accountRepository.findByGroupIdAndFatherNumberOrderByAccountNumber(groupId, accountNumber).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account has child accounts");
        }
        String summary = summary(groupId, account);
        accountRepository.delete(account);
        accountRepository.flush();
        auditService.recordBusinessEvent("ACCOUNT_DELETED", summary);
    }

    private void validate(long groupId, AccountForm form, Long existingAccountNumber) {
        if (existingAccountNumber == null
                && accountRepository.existsByGroupIdAndAccountNumber(groupId, form.getAccountNumber())) {
            throw new AccountFormValidationException("accountNumber", "account.error.duplicate");
        }
        long currentNumber = existingAccountNumber == null ? form.getAccountNumber() : existingAccountNumber;
        Long fatherNumber = form.getFatherNumber();
        if (fatherNumber == null || fatherNumber < 1) {
            return;
        }
        if (fatherNumber == currentNumber) {
            throw new AccountFormValidationException("fatherNumber", "account.error.selfParent");
        }
        Account parent = accountRepository.findByGroupIdAndAccountNumber(groupId, fatherNumber)
                .orElseThrow(() -> new AccountFormValidationException("fatherNumber", "account.error.parentMissing"));
        Set<Long> visited = new HashSet<>();
        Long ancestorNumber = parent.getFatherNumber();
        while (ancestorNumber != null && ancestorNumber > 0 && visited.add(ancestorNumber)) {
            if (ancestorNumber == currentNumber) {
                throw new AccountFormValidationException("fatherNumber", "account.error.parentCycle");
            }
            ancestorNumber = accountRepository.findByGroupIdAndAccountNumber(groupId, ancestorNumber)
                    .map(Account::getFatherNumber)
                    .orElse(null);
        }
    }

    private void apply(Account account, AccountForm form) {
        account.setName(clean(form.getName()));
        account.setCleanName(clean(form.getCleanName()));
        account.setEnglishName(clean(form.getEnglishName()));
        account.setEnglishCleanName(clean(form.getEnglishCleanName()));
        account.setAddress1(clean(form.getAddress1()));
        account.setAddress2(clean(form.getAddress2()));
        account.setHomePhone(clean(form.getHomePhone()));
        account.setWorkPhone(clean(form.getWorkPhone()));
        account.setFaxPhone(clean(form.getFaxPhone()));
        account.setSolarPhone(clean(form.getSolarPhone()));
        account.setWorkVatNumber(form.getWorkVatNumber());
        account.setBranch(form.getBranch());
        account.setAccountType(form.getAccountType());
        account.setCurrency(form.getCurrency());
        account.setActive(Boolean.TRUE.equals(form.getActive()));
        account.setFatherNumber(form.getFatherNumber());
        account.setDetailAccount(Boolean.TRUE.equals(form.getDetailAccount()));
        account.setChildCount(form.getChildCount());
        account.setViewLevel(form.getViewLevel());
        account.setInitialBalance(form.getInitialBalance());
        account.setAccountCurrencyInitialBalance(form.getAccountCurrencyInitialBalance());
        account.setEstimatedBalance(form.getEstimatedBalance());
        account.setAccountCurrencyEstimatedBalance(form.getAccountCurrencyEstimatedBalance());
        account.setRemark(clean(form.getRemark()));
    }

    private Account requiredAccount(long groupId, long accountNumber) {
        requireGroup(groupId);
        return accountRepository.findByGroupIdAndAccountNumber(groupId, accountNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    private void requireGroup(long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Business group not found");
        }
    }

    private String summary(long groupId, Account account) {
        return "groupId=" + groupId + "; accountNumber=" + account.getAccountNumber() + "; name=" + account.getName()
                + "; active=" + account.getActive();
    }

    private String clean(String value) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim();
        return cleaned.isEmpty() ? null : cleaned;
    }

    public static class AccountFormValidationException extends RuntimeException {
        private final String field;
        private final String messageKey;

        AccountFormValidationException(String field, String messageKey) {
            this.field = field;
            this.messageKey = messageKey;
        }

        public String getField() {
            return field;
        }

        public String getMessageKey() {
            return messageKey;
        }
    }
}
