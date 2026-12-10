package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountHierarchyNode;
import com.egfs.erp.accounting.dto.AccountHierarchyView;
import com.egfs.erp.accounting.repository.AccountRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AccountHierarchyService {

    private final AccountRepository accountRepository;

    public AccountHierarchyService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_READ')")
    @Transactional(readOnly = true)
    public AccountHierarchyView hierarchy(long groupId) {
        List<Account> accounts = accountRepository.findAllByGroupIdOrderByAccountNumber(groupId);
        if (accounts.isEmpty()) {
            return AccountHierarchyView.empty();
        }
        Map<Long, Account> byNumber = new HashMap<>();
        accounts.forEach(account -> byNumber.put(account.getAccountNumber(), account));
        Set<Long> cycleMembers = findCycleMembers(accounts, byNumber);
        Map<Long, List<Account>> childrenByParent = new HashMap<>();
        List<Account> roots = new ArrayList<>();
        List<Account> orphans = new ArrayList<>();
        List<Account> cycles = new ArrayList<>();

        for (Account account : accounts) {
            Long number = account.getAccountNumber();
            Long father = account.getFatherNumber();
            if (cycleMembers.contains(number) && father != null && cycleMembers.contains(father)) {
                cycles.add(account);
            } else if (father == null || father < 1) {
                roots.add(account);
            } else if (!byNumber.containsKey(father)) {
                orphans.add(account);
            } else {
                childrenByParent.computeIfAbsent(father, ignored -> new ArrayList<>()).add(account);
            }
        }

        return new AccountHierarchyView(
                roots.stream().map(account -> toNode(account, childrenByParent)).toList(),
                orphans.stream().map(account -> toNode(account, childrenByParent)).toList(),
                cycles.stream().map(account -> toNode(account, childrenByParent)).toList(),
                accounts.size());
    }

    private Set<Long> findCycleMembers(List<Account> accounts, Map<Long, Account> byNumber) {
        Set<Long> cycleMembers = new HashSet<>();
        Map<Long, Integer> states = new HashMap<>();
        for (Account account : accounts) {
            if (Integer.valueOf(2).equals(states.get(account.getAccountNumber()))) {
                continue;
            }
            List<Long> path = new ArrayList<>();
            Map<Long, Integer> positions = new HashMap<>();
            Long current = account.getAccountNumber();
            while (current != null && byNumber.containsKey(current) && !Integer.valueOf(2).equals(states.get(current))) {
                if (Integer.valueOf(1).equals(states.get(current)) && positions.containsKey(current)) {
                    cycleMembers.addAll(path.subList(positions.get(current), path.size()));
                    break;
                }
                states.put(current, 1);
                positions.put(current, path.size());
                path.add(current);
                Long father = byNumber.get(current).getFatherNumber();
                current = father == null || father < 1 ? null : father;
            }
            path.forEach(number -> states.put(number, 2));
        }
        return cycleMembers;
    }

    private AccountHierarchyNode toNode(Account account, Map<Long, List<Account>> childrenByParent) {
        List<AccountHierarchyNode> children = childrenByParent
                .getOrDefault(account.getAccountNumber(), List.of())
                .stream().map(child -> toNode(child, childrenByParent)).toList();
        return new AccountHierarchyNode(
                account.getAccountNumber(), account.getName(), account.getEnglishName(), account.getAccountType(),
                account.getCurrency(), account.getActive(), account.getDetailAccount(), account.getChildCount(),
                account.getViewLevel(),
                AccountBalanceCalculator.calculate(account.getInitialBalance(), account.getDebitSum(), account.getCreditSum()),
                AccountBalanceCalculator.calculate(account.getAccountCurrencyInitialBalance(),
                        account.getAccountCurrencyDebitSum(), account.getAccountCurrencyCreditSum()), children);
    }
}
