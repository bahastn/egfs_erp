package com.egfs.erp.organization.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "business_group")
public class BusinessGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "base_currency")
    private Short baseCurrency;

    @Column(name = "legacy_group_id")
    private Long legacyGroupId;

    @Column(name = "data_version_no")
    private Long dataVersionNo;

    @Column(name = "sub_name", length = 50)
    private String subName;

    @Column(length = 50)
    private String address1;

    @Column(length = 50)
    private String address2;

    @Column(name = "email_address", length = 40)
    private String emailAddress;

    @Column(length = 20)
    private String phone;

    @Column(length = 20)
    private String fax;

    @Column(name = "po_box", length = 8)
    private String poBox;

    @Column(name = "period_description", length = 50)
    private String periodDescription;

    @Column(name = "period_starting_date")
    private LocalDate periodStartingDate;

    @Column(name = "period_ending_date")
    private LocalDate periodEndingDate;

    @Column(name = "vat_id")
    private Long vatId;

    @Column(name = "payroll_id")
    private Long payrollId;

    @Column(name = "default_currency")
    private Short defaultCurrency;

    @Column(name = "vat_percent")
    private Double vatPercent;

    @Column(name = "it_deduct_amount")
    private Double itDeductAmount;

    @Column(name = "it_file_no", length = 20)
    private String itFileNo;

    @Column(name = "tax_department", length = 30)
    private String taxDepartment;

    protected BusinessGroup() {
    }

    public BusinessGroup(String code, String name, Short baseCurrency) {
        this.code = code;
        this.name = name;
        this.baseCurrency = baseCurrency;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public Short getBaseCurrency() {
        return baseCurrency;
    }

    public Long getLegacyGroupId() { return legacyGroupId; }
    public Long getDataVersionNo() { return dataVersionNo; }
    public String getSubName() { return subName; }
    public String getAddress1() { return address1; }
    public String getAddress2() { return address2; }
    public String getEmailAddress() { return emailAddress; }
    public String getPhone() { return phone; }
    public String getFax() { return fax; }
    public String getPoBox() { return poBox; }
    public String getPeriodDescription() { return periodDescription; }
    public LocalDate getPeriodStartingDate() { return periodStartingDate; }
    public LocalDate getPeriodEndingDate() { return periodEndingDate; }
    public Long getVatId() { return vatId; }
    public Long getPayrollId() { return payrollId; }
    public Short getDefaultCurrency() { return defaultCurrency; }
    public Double getVatPercent() { return vatPercent; }
    public Double getItDeductAmount() { return itDeductAmount; }
    public String getItFileNo() { return itFileNo; }
    public String getTaxDepartment() { return taxDepartment; }

    public void setLegacyGroupId(Long value) { legacyGroupId = value; }
    public void setDataVersionNo(Long value) { dataVersionNo = value; }
    public void setSubName(String value) { subName = value; }
    public void setAddress1(String value) { address1 = value; }
    public void setAddress2(String value) { address2 = value; }
    public void setEmailAddress(String value) { emailAddress = value; }
    public void setPhone(String value) { phone = value; }
    public void setFax(String value) { fax = value; }
    public void setPoBox(String value) { poBox = value; }
    public void setPeriodDescription(String value) { periodDescription = value; }
    public void setPeriodStartingDate(LocalDate value) { periodStartingDate = value; }
    public void setPeriodEndingDate(LocalDate value) { periodEndingDate = value; }
    public void setVatId(Long value) { vatId = value; }
    public void setPayrollId(Long value) { payrollId = value; }
    public void setDefaultCurrency(Short value) { defaultCurrency = value; }
    public void setVatPercent(Double value) { vatPercent = value; }
    public void setItDeductAmount(Double value) { itDeductAmount = value; }
    public void setItFileNo(String value) { itFileNo = value; }
    public void setTaxDepartment(String value) { taxDepartment = value; }

    public void update(String code, String name, Short baseCurrency) {
        this.code = code;
        this.name = name;
        this.baseCurrency = baseCurrency;
    }
}
