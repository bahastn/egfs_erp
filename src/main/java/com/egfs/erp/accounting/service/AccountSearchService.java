package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountSearchCriteria;
import com.egfs.erp.accounting.dto.AccountView;
import com.egfs.erp.accounting.repository.AccountRepository;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalLong;

@Service
public class AccountSearchService {

    private final AccountRepository accountRepository;

    public AccountSearchService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_READ')")
    @Transactional(readOnly = true)
    public Page<AccountView> search(AccountSearchCriteria criteria) {
        Specification<Account> specification = buildSpecification(criteria);
        Sort sort = Sort.by(criteria.direction(), criteria.sort().property());
        PageRequest pageable = PageRequest.of(criteria.page(), criteria.size(), sort);
        return accountRepository.findAll(specification, pageable).map(this::toView);
    }

    private Specification<Account> buildSpecification(AccountSearchCriteria criteria) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("groupId"), criteria.groupId()));
            if (criteria.activeOnly()) {
                predicates.add(builder.isTrue(root.get("active")));
            }
            String text = criteria.query() == null ? "" : criteria.query().trim();
            if (!text.isEmpty()) {
                predicates.add(searchPredicate(root, builder, criteria, text));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Predicate searchPredicate(jakarta.persistence.criteria.Root<Account> root,
                                      jakarta.persistence.criteria.CriteriaBuilder builder,
                                      AccountSearchCriteria criteria, String text) {
        return switch (criteria.field()) {
            case ACCOUNT_NUMBER -> numericPredicate(root, builder, "accountNumber", text);
            case WORK_VAT_NUMBER -> numericPredicate(root, builder, "workVatNumber", text);
            case NAME -> textPredicate(root, builder, text, "name", "cleanName");
            case ENGLISH_NAME -> textPredicate(root, builder, text, "englishName", "englishCleanName");
            case PHONE -> textPredicate(root, builder, text, "homePhone", "workPhone", "faxPhone", "solarPhone");
            case ADDRESS -> textPredicate(root, builder, text, "address1", "address2");
        };
    }

    private Predicate numericPredicate(jakarta.persistence.criteria.Root<Account> root,
                                       jakarta.persistence.criteria.CriteriaBuilder builder,
                                       String property, String text) {
        OptionalLong value = parseLong(text);
        return value.isPresent() ? builder.equal(root.get(property), value.getAsLong()) : builder.disjunction();
    }

    private Predicate textPredicate(jakarta.persistence.criteria.Root<Account> root,
                                    jakarta.persistence.criteria.CriteriaBuilder builder,
                                    String text, String... properties) {
        String pattern = "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%";
        Predicate[] matches = new Predicate[properties.length];
        for (int i = 0; i < properties.length; i++) {
            Expression<String> lowered = builder.lower(root.get(properties[i]));
            matches[i] = builder.like(lowered, pattern, '\\');
        }
        return builder.or(matches);
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private OptionalLong parseLong(String value) {
        try {
            return OptionalLong.of(Long.parseLong(value));
        } catch (NumberFormatException exception) {
            return OptionalLong.empty();
        }
    }

    private AccountView toView(Account account) {
        return new AccountView(
                account.getId(), account.getAccountNumber(), account.getName(), account.getEnglishName(),
                account.getAccountType(), account.getCurrency(), account.getActive(),
                AccountBalanceCalculator.calculate(account.getInitialBalance(), account.getDebitSum(), account.getCreditSum()),
                AccountBalanceCalculator.calculate(account.getAccountCurrencyInitialBalance(),
                        account.getAccountCurrencyDebitSum(), account.getAccountCurrencyCreditSum()),
                account.getEstimatedBalance(), account.getLastAccountingTransactionAt(),
                account.getLastStockTransactionAt(), account.getRemark());
    }
}
