package com.egfs.erp.accounting.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class AccountForm {

    @NotNull(message = "{validation.required}")
    @Positive(message = "{validation.positive}")
    private Long accountNumber;

    @NotBlank(message = "{validation.required}")
    @Size(max = 50, message = "{validation.maxLength}")
    private String name;

    @Size(max = 30, message = "{validation.maxLength}")
    private String cleanName;

    @Size(max = 50, message = "{validation.maxLength}")
    private String englishName;

    @Size(max = 30, message = "{validation.maxLength}")
    private String englishCleanName;

    @Size(max = 50, message = "{validation.maxLength}")
    private String address1;

    @Size(max = 50, message = "{validation.maxLength}")
    private String address2;

    @Size(max = 20, message = "{validation.maxLength}")
    private String homePhone;

    @Size(max = 20, message = "{validation.maxLength}")
    private String workPhone;

    @Size(max = 20, message = "{validation.maxLength}")
    private String faxPhone;

    @Size(max = 20, message = "{validation.maxLength}")
    private String solarPhone;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Long workVatNumber;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Short branch;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Short accountType;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Short currency;

    private Boolean active;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Long fatherNumber;

    private Boolean detailAccount;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Short childCount;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Short viewLevel;

    @Digits(integer = 15, fraction = 4, message = "{validation.money}")
    private BigDecimal initialBalance;

    @Digits(integer = 15, fraction = 4, message = "{validation.money}")
    private BigDecimal accountCurrencyInitialBalance;

    @Digits(integer = 15, fraction = 4, message = "{validation.money}")
    private BigDecimal estimatedBalance;

    @Digits(integer = 15, fraction = 4, message = "{validation.money}")
    private BigDecimal accountCurrencyEstimatedBalance;

    @Size(max = 50, message = "{validation.maxLength}")
    private String remark;

    public Long getAccountNumber() { return accountNumber; }
    public void setAccountNumber(Long value) { accountNumber = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public String getCleanName() { return cleanName; }
    public void setCleanName(String value) { cleanName = value; }
    public String getEnglishName() { return englishName; }
    public void setEnglishName(String value) { englishName = value; }
    public String getEnglishCleanName() { return englishCleanName; }
    public void setEnglishCleanName(String value) { englishCleanName = value; }
    public String getAddress1() { return address1; }
    public void setAddress1(String value) { address1 = value; }
    public String getAddress2() { return address2; }
    public void setAddress2(String value) { address2 = value; }
    public String getHomePhone() { return homePhone; }
    public void setHomePhone(String value) { homePhone = value; }
    public String getWorkPhone() { return workPhone; }
    public void setWorkPhone(String value) { workPhone = value; }
    public String getFaxPhone() { return faxPhone; }
    public void setFaxPhone(String value) { faxPhone = value; }
    public String getSolarPhone() { return solarPhone; }
    public void setSolarPhone(String value) { solarPhone = value; }
    public Long getWorkVatNumber() { return workVatNumber; }
    public void setWorkVatNumber(Long value) { workVatNumber = value; }
    public Short getBranch() { return branch; }
    public void setBranch(Short value) { branch = value; }
    public Short getAccountType() { return accountType; }
    public void setAccountType(Short value) { accountType = value; }
    public Short getCurrency() { return currency; }
    public void setCurrency(Short value) { currency = value; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean value) { active = value; }
    public Long getFatherNumber() { return fatherNumber; }
    public void setFatherNumber(Long value) { fatherNumber = value; }
    public Boolean getDetailAccount() { return detailAccount; }
    public void setDetailAccount(Boolean value) { detailAccount = value; }
    public Short getChildCount() { return childCount; }
    public void setChildCount(Short value) { childCount = value; }
    public Short getViewLevel() { return viewLevel; }
    public void setViewLevel(Short value) { viewLevel = value; }
    public BigDecimal getInitialBalance() { return initialBalance; }
    public void setInitialBalance(BigDecimal value) { initialBalance = value; }
    public BigDecimal getAccountCurrencyInitialBalance() { return accountCurrencyInitialBalance; }
    public void setAccountCurrencyInitialBalance(BigDecimal value) { accountCurrencyInitialBalance = value; }
    public BigDecimal getEstimatedBalance() { return estimatedBalance; }
    public void setEstimatedBalance(BigDecimal value) { estimatedBalance = value; }
    public BigDecimal getAccountCurrencyEstimatedBalance() { return accountCurrencyEstimatedBalance; }
    public void setAccountCurrencyEstimatedBalance(BigDecimal value) { accountCurrencyEstimatedBalance = value; }
    public String getRemark() { return remark; }
    public void setRemark(String value) { remark = value; }
}
