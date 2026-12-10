package com.egfs.erp.organization.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class BusinessGroupForm {

    @NotBlank(message = "{validation.required}")
    @Size(max = 40, message = "{validation.maxLength}")
    private String code;

    @NotBlank(message = "{validation.required}")
    @Size(max = 50, message = "{validation.maxLength}")
    private String name;

    @Min(value = 0, message = "{validation.nonNegative}")
    private Short baseCurrency;

    private Long legacyGroupId;

    @Size(max = 50, message = "{validation.maxLength}")
    private String subName;

    @Size(max = 50, message = "{validation.maxLength}")
    private String address1;

    @Size(max = 50, message = "{validation.maxLength}")
    private String address2;

    @Size(max = 40, message = "{validation.maxLength}")
    private String emailAddress;

    @Size(max = 20, message = "{validation.maxLength}")
    private String phone;

    @Size(max = 20, message = "{validation.maxLength}")
    private String fax;

    @Size(max = 8, message = "{validation.maxLength}")
    private String poBox;

    @Size(max = 50, message = "{validation.maxLength}")
    private String periodDescription;

    private LocalDate periodStartingDate;
    private LocalDate periodEndingDate;
    private Long vatId;
    private Long payrollId;
    private Short defaultCurrency;
    private Double vatPercent;
    private Double itDeductAmount;

    @Size(max = 20, message = "{validation.maxLength}")
    private String itFileNo;

    @Size(max = 30, message = "{validation.maxLength}")
    private String taxDepartment;

    public BusinessGroupForm() {
    }

    public BusinessGroupForm(String code, String name, Short baseCurrency) {
        this.code = code;
        this.name = name;
        this.baseCurrency = baseCurrency;
    }

    public String getCode() { return code; }
    public void setCode(String value) { code = value; }
    public String getName() { return name; }
    public void setName(String value) { name = value; }
    public Short getBaseCurrency() { return baseCurrency; }
    public void setBaseCurrency(Short value) { baseCurrency = value; }
    public Long getLegacyGroupId() { return legacyGroupId; }
    public void setLegacyGroupId(Long value) { legacyGroupId = value; }
    public String getSubName() { return subName; }
    public void setSubName(String value) { subName = value; }
    public String getAddress1() { return address1; }
    public void setAddress1(String value) { address1 = value; }
    public String getAddress2() { return address2; }
    public void setAddress2(String value) { address2 = value; }
    public String getEmailAddress() { return emailAddress; }
    public void setEmailAddress(String value) { emailAddress = value; }
    public String getPhone() { return phone; }
    public void setPhone(String value) { phone = value; }
    public String getFax() { return fax; }
    public void setFax(String value) { fax = value; }
    public String getPoBox() { return poBox; }
    public void setPoBox(String value) { poBox = value; }
    public String getPeriodDescription() { return periodDescription; }
    public void setPeriodDescription(String value) { periodDescription = value; }
    public LocalDate getPeriodStartingDate() { return periodStartingDate; }
    public void setPeriodStartingDate(LocalDate value) { periodStartingDate = value; }
    public LocalDate getPeriodEndingDate() { return periodEndingDate; }
    public void setPeriodEndingDate(LocalDate value) { periodEndingDate = value; }
    public Long getVatId() { return vatId; }
    public void setVatId(Long value) { vatId = value; }
    public Long getPayrollId() { return payrollId; }
    public void setPayrollId(Long value) { payrollId = value; }
    public Short getDefaultCurrency() { return defaultCurrency; }
    public void setDefaultCurrency(Short value) { defaultCurrency = value; }
    public Double getVatPercent() { return vatPercent; }
    public void setVatPercent(Double value) { vatPercent = value; }
    public Double getItDeductAmount() { return itDeductAmount; }
    public void setItDeductAmount(Double value) { itDeductAmount = value; }
    public String getItFileNo() { return itFileNo; }
    public void setItFileNo(String value) { itFileNo = value; }
    public String getTaxDepartment() { return taxDepartment; }
    public void setTaxDepartment(String value) { taxDepartment = value; }
}
