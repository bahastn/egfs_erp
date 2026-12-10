package com.egfs.erp.accounting.service;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.dto.AccountDetailsResult;
import com.egfs.erp.accounting.dto.AccountDetailsView;
import com.egfs.erp.accounting.dto.AccountSummary;
import com.egfs.erp.accounting.repository.AccountRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AccountDetailsService {

    private final AccountRepository accountRepository;

    public AccountDetailsService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @PreAuthorize("hasAuthority('ACCOUNT_READ')")
    @Transactional(readOnly = true)
    public Optional<AccountDetailsResult> find(long groupId, long accountNumber) {
        return accountRepository.findByGroupIdAndAccountNumber(groupId, accountNumber).map(account -> {
            AccountSummary parent = null;
            if (account.getFatherNumber() != null && account.getFatherNumber() > 0) {
                parent = accountRepository.findByGroupIdAndAccountNumber(groupId, account.getFatherNumber())
                        .map(this::toSummary)
                        .orElse(null);
            }
            return new AccountDetailsResult(toDetails(account), parent,
                    accountRepository.findByGroupIdAndFatherNumberOrderByAccountNumber(groupId, accountNumber)
                            .stream().map(this::toSummary).toList());
        });
    }

    private AccountSummary toSummary(Account account) {
        return new AccountSummary(account.getAccountNumber(), account.getName(), account.getEnglishName(), account.getActive());
    }

    private AccountDetailsView toDetails(Account account) {
        return new AccountDetailsView(
                account.getGroupId(), account.getAccountNumber(), account.getCleanName(), account.getEnglishCleanName(),
                account.getName(), account.getEnglishName(), account.getAddress1(), account.getAddress2(),
                account.getHomePhone(), account.getWorkPhone(), account.getFaxPhone(), account.getSolarPhone(),
                account.getWorkVatNumber(), account.getBranch(), account.getAccountType(), account.getCurrency(),
                account.getActive(), account.getFatherNumber(), account.getChildCount(), account.getViewLevel(),
                account.getDetailAccount(), account.getInitialBalance(), account.getDebitSum(), account.getCreditSum(),
                AccountBalanceCalculator.calculate(account.getInitialBalance(), account.getDebitSum(), account.getCreditSum()),
                account.getAccountCurrencyInitialBalance(), account.getAccountCurrencyDebitSum(),
                account.getAccountCurrencyCreditSum(),
                AccountBalanceCalculator.calculate(account.getAccountCurrencyInitialBalance(),
                        account.getAccountCurrencyDebitSum(), account.getAccountCurrencyCreditSum()),
                account.getEstimatedBalance(), account.getAccountCurrencyEstimatedBalance(), account.getRemark(),
                account.getLastAccountingTransactionAt(), account.getLastStockTransactionAt());
    }
}
