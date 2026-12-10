package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.accounting.repository.AccountTypeCount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AccountDashboardService {

    private final AccountRepository accountRepository;

    public AccountDashboardService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStatistics statistics(long groupId) {
        List<AccountTypeCount> counts = accountRepository.countByType(groupId);
        return new DashboardStatistics(
                accountRepository.countByGroupId(groupId),
                accountRepository.countByGroupIdAndActiveTrue(groupId),
                accountRepository.countByGroupIdAndDetailAccountTrue(groupId),
                counts.stream().map(count -> count.getCode() == null ? "—" : count.getCode().toString()).toList(),
                counts.stream().map(AccountTypeCount::getTotal).toList());
    }

    public record DashboardStatistics(
            long totalAccounts,
            long activeAccounts,
            long detailAccounts,
            List<String> accountTypeLabels,
            List<Long> accountTypeValues
    ) {
    }
}
