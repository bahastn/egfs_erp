package com.egfs.erp.accounting.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "account")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private Long groupId;

    @Column(name = "account_number", nullable = false)
    private Long accountNumber;

    @Column(name = "clean_name", length = 30)
    private String cleanName;

    @Column(name = "english_clean_name", length = 30)
    private String englishCleanName;

    @Column(length = 50)
    private String name;

    @Column(name = "english_name", length = 50)
    private String englishName;

    @Column(length = 50)
    private String address1;

    @Column(length = 50)
    private String address2;

    @Column(name = "home_phone", length = 20)
    private String homePhone;

    @Column(name = "work_phone", length = 20)
    private String workPhone;

    @Column(name = "fax_phone", length = 20)
    private String faxPhone;

    @Column(name = "solar_phone", length = 20)
    private String solarPhone;

    @Column(name = "work_vat_number")
    private Long workVatNumber;

    private Short branch;

    @Column(name = "account_type")
    private Short accountType;

    private Short currency;

    private Boolean active;

    @Column(name = "father_number")
    private Long fatherNumber;

    @Column(name = "detail_account")
    private Boolean detailAccount;

    @Column(name = "child_count")
    private Short childCount;

    @Column(name = "view_level")
    private Short viewLevel;

    @Column(name = "initial_balance", precision = 19, scale = 4)
    private BigDecimal initialBalance;

    @Column(name = "debit_sum", precision = 19, scale = 4)
    private BigDecimal debitSum;

    @Column(name = "credit_sum", precision = 19, scale = 4)
    private BigDecimal creditSum;

    @Column(name = "account_currency_initial_balance", precision = 19, scale = 4)
    private BigDecimal accountCurrencyInitialBalance;

    @Column(name = "account_currency_debit_sum", precision = 19, scale = 4)
    private BigDecimal accountCurrencyDebitSum;

    @Column(name = "account_currency_credit_sum", precision = 19, scale = 4)
    private BigDecimal accountCurrencyCreditSum;

    @Column(name = "estimated_balance", precision = 19, scale = 4)
    private BigDecimal estimatedBalance;

    @Column(name = "account_currency_estimated_balance", precision = 19, scale = 4)
    private BigDecimal accountCurrencyEstimatedBalance;

    @Column(length = 50)
    private String remark;

    @Column(name = "last_accounting_transaction_at")
    private LocalDateTime lastAccountingTransactionAt;

    @Column(name = "last_stock_transaction_at")
    private LocalDateTime lastStockTransactionAt;

    protected Account() {
    }

    public Account(Long groupId, Long accountNumber, String name) {
        this.groupId = groupId;
        this.accountNumber = accountNumber;
        this.name = name;
    }

    public Long getId() { return id; }
    public Long getGroupId() { return groupId; }
    public Long getAccountNumber() { return accountNumber; }
    public String getCleanName() { return cleanName; }
    public String getEnglishCleanName() { return englishCleanName; }
    public String getName() { return name; }
    public String getEnglishName() { return englishName; }
    public String getAddress1() { return address1; }
    public String getAddress2() { return address2; }
    public String getHomePhone() { return homePhone; }
    public String getWorkPhone() { return workPhone; }
    public String getFaxPhone() { return faxPhone; }
    public String getSolarPhone() { return solarPhone; }
    public Long getWorkVatNumber() { return workVatNumber; }
    public Short getBranch() { return branch; }
    public Short getAccountType() { return accountType; }
    public Short getCurrency() { return currency; }
    public Boolean getActive() { return active; }
    public Long getFatherNumber() { return fatherNumber; }
    public Boolean getDetailAccount() { return detailAccount; }
    public Short getChildCount() { return childCount; }
    public Short getViewLevel() { return viewLevel; }
    public BigDecimal getInitialBalance() { return initialBalance; }
    public BigDecimal getDebitSum() { return debitSum; }
    public BigDecimal getCreditSum() { return creditSum; }
    public BigDecimal getAccountCurrencyInitialBalance() { return accountCurrencyInitialBalance; }
    public BigDecimal getAccountCurrencyDebitSum() { return accountCurrencyDebitSum; }
    public BigDecimal getAccountCurrencyCreditSum() { return accountCurrencyCreditSum; }
    public BigDecimal getEstimatedBalance() { return estimatedBalance; }
    public BigDecimal getAccountCurrencyEstimatedBalance() { return accountCurrencyEstimatedBalance; }
    public String getRemark() { return remark; }
    public LocalDateTime getLastAccountingTransactionAt() { return lastAccountingTransactionAt; }
    public LocalDateTime getLastStockTransactionAt() { return lastStockTransactionAt; }

    public void setName(String value) { name = value; }
    public void setCleanName(String value) { cleanName = value; }
    public void setEnglishCleanName(String value) { englishCleanName = value; }
    public void setEnglishName(String value) { englishName = value; }
    public void setAddress1(String value) { address1 = value; }
    public void setAddress2(String value) { address2 = value; }
    public void setHomePhone(String value) { homePhone = value; }
    public void setWorkPhone(String value) { workPhone = value; }
    public void setFaxPhone(String value) { faxPhone = value; }
    public void setSolarPhone(String value) { solarPhone = value; }
    public void setWorkVatNumber(Long value) { workVatNumber = value; }
    public void setBranch(Short value) { branch = value; }
    public void setAccountType(Short value) { accountType = value; }
    public void setCurrency(Short value) { currency = value; }
    public void setActive(Boolean value) { active = value; }
    public void setFatherNumber(Long value) { fatherNumber = value; }
    public void setDetailAccount(Boolean value) { detailAccount = value; }
    public void setChildCount(Short value) { childCount = value; }
    public void setViewLevel(Short value) { viewLevel = value; }
    public void setInitialBalance(BigDecimal value) { initialBalance = value; }
    public void setDebitSum(BigDecimal value) { debitSum = value; }
    public void setCreditSum(BigDecimal value) { creditSum = value; }
    public void setAccountCurrencyInitialBalance(BigDecimal value) { accountCurrencyInitialBalance = value; }
    public void setAccountCurrencyDebitSum(BigDecimal value) { accountCurrencyDebitSum = value; }
    public void setAccountCurrencyCreditSum(BigDecimal value) { accountCurrencyCreditSum = value; }
    public void setEstimatedBalance(BigDecimal value) { estimatedBalance = value; }
    public void setAccountCurrencyEstimatedBalance(BigDecimal value) { accountCurrencyEstimatedBalance = value; }
    public void setRemark(String value) { remark = value; }
    public void setLastAccountingTransactionAt(LocalDateTime value) { lastAccountingTransactionAt = value; }
    public void setLastStockTransactionAt(LocalDateTime value) { lastStockTransactionAt = value; }
}
