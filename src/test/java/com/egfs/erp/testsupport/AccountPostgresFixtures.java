package com.egfs.erp.testsupport;

import com.egfs.erp.accounting.domain.Account;
import com.egfs.erp.accounting.repository.AccountRepository;
import com.egfs.erp.organization.domain.BusinessGroup;
import com.egfs.erp.organization.repository.BusinessGroupRepository;

import java.math.BigDecimal;

public final class AccountPostgresFixtures {

    private AccountPostgresFixtures() {
    }

    public static Fixture seed(AccountRepository accounts, BusinessGroupRepository groups) {
        accounts.deleteAll();
        groups.deleteAll();
        BusinessGroup main = groups.save(new BusinessGroup("LEGACY_TEST", "Recovered chart fixture", (short) 1));
        BusinessGroup other = groups.save(new BusinessGroup("OTHER_TEST", "Other chart fixture", (short) 1));
        BusinessGroup empty = groups.save(new BusinessGroup("EMPTY_TEST", "Empty chart fixture", (short) 1));

        save(accounts, main, 100L, "الأصول", "Assets", 0L, (short) 2, (short) 1);
        Account cash = save(accounts, main, 110L, "النقدية", "Cash Register", 100L, (short) 0, (short) 2);
        cash.setCleanName("النقدية");
        cash.setEnglishCleanName("cash register");
        cash.setWorkPhone("+970-110");
        cash.setHomePhone("+970-111");
        cash.setFaxPhone("+970-112");
        cash.setSolarPhone("+970-113");
        cash.setWorkVatNumber(123456789L);
        cash.setAddress1("غزة");
        cash.setAddress2("فلسطين");
        cash.setCurrency((short) 2);
        cash.setInitialBalance(new BigDecimal("10.0000"));
        cash.setDebitSum(new BigDecimal("5.0000"));
        cash.setCreditSum(new BigDecimal("3.0000"));
        cash.setAccountCurrencyInitialBalance(new BigDecimal("20.0000"));
        cash.setAccountCurrencyDebitSum(new BigDecimal("7.0000"));
        cash.setAccountCurrencyCreditSum(new BigDecimal("2.0000"));
        cash.setEstimatedBalance(new BigDecimal("8.0000"));
        cash.setAccountCurrencyEstimatedBalance(new BigDecimal("15.0000"));
        accounts.save(cash);
        save(accounts, main, 120L, "البنك", "Bank", 100L, (short) 0, (short) 2);
        Account liabilities = save(accounts, main, 200L, "الالتزامات", "Liabilities", null, (short) 0, (short) 1);
        liabilities.setInitialBalance(null);
        liabilities.setDebitSum(null);
        liabilities.setCreditSum(null);
        accounts.save(liabilities);
        save(accounts, main, 210L, "جذر سالب", "Negative Root", -1L, (short) 0, (short) 1);
        save(accounts, main, 300L, "حساب مفقود الأب", "Missing Parent", 999L, (short) 0, (short) 2);
        save(accounts, main, 400L, "دورة أ", "Cycle A", 410L, (short) 1, (short) 1);
        save(accounts, main, 410L, "دورة ب", "Cycle B", 400L, (short) 1, (short) 1);
        save(accounts, main, 420L, "تابع للدورة", "Child of Cycle", 400L, (short) 0, (short) 2);
        save(accounts, main, 500L, "مرجع ذاتي", "Self Reference", 500L, (short) 1, (short) 1);
        save(accounts, other, 110L, "النقدية", "Cash Register", 0L, (short) 0, (short) 1);
        return new Fixture(main, other, empty);
    }

    public static void addPaginationAccounts(AccountRepository accounts, BusinessGroup group) {
        for (int index = 0; index < 5; index++) {
            Account account = save(accounts, group, 700L + index, "Page " + index, "Page " + index,
                    0L, (short) 0, (short) 1);
            Boolean active = index < 3 ? Boolean.TRUE : index == 3 ? Boolean.FALSE : null;
            account.setActive(active);
            accounts.save(account);
        }
    }

    private static Account save(AccountRepository accounts, BusinessGroup group, long number, String name,
                                String englishName, Long father, short childCount, short viewLevel) {
        Account account = new Account(group.getId(), number, name);
        account.setEnglishName(englishName);
        account.setFatherNumber(father);
        account.setChildCount(childCount);
        account.setViewLevel(viewLevel);
        account.setActive(true);
        account.setDetailAccount(childCount == 0);
        account.setAccountType((short) 1);
        account.setCurrency((short) 1);
        account.setInitialBalance(new BigDecimal("100.0000"));
        account.setDebitSum(new BigDecimal("25.5000"));
        account.setCreditSum(new BigDecimal("20.2500"));
        account.setAccountCurrencyInitialBalance(new BigDecimal("50.0000"));
        account.setAccountCurrencyDebitSum(new BigDecimal("10.0000"));
        account.setAccountCurrencyCreditSum(new BigDecimal("5.0000"));
        account.setRemark("Synthetic PostgreSQL validation fixture");
        return accounts.save(account);
    }

    public record Fixture(BusinessGroup main, BusinessGroup other, BusinessGroup empty) {
    }
}
