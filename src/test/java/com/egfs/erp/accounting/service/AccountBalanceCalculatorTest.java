package com.egfs.erp.accounting.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class AccountBalanceCalculatorTest {

    @Test
    void addsInitialBalanceAndDebitsThenSubtractsCredits() {
        BigDecimal result = AccountBalanceCalculator.calculate(
                new BigDecimal("100.25"), new BigDecimal("30.10"), new BigDecimal("20.05"));

        assertThat(result).isEqualByComparingTo("110.30");
    }

    @Test
    void supportsNegativeInitialBalanceWithoutBranchingError() {
        BigDecimal result = AccountBalanceCalculator.calculate(
                new BigDecimal("-50"), new BigDecimal("10"), new BigDecimal("5"));

        assertThat(result).isEqualByComparingTo("-45");
    }

    @Test
    void preservesZeroBalance() {
        BigDecimal result = AccountBalanceCalculator.calculate(
                new BigDecimal("0"), new BigDecimal("12"), new BigDecimal("12"));

        assertThat(result).isEqualByComparingTo("0");
    }

    @Test
    void doesNotTurnMissingLegacyValuesIntoZero() {
        assertThat(AccountBalanceCalculator.calculate(null, BigDecimal.ONE, BigDecimal.ZERO)).isNull();
        assertThat(AccountBalanceCalculator.calculate(BigDecimal.ZERO, null, BigDecimal.ZERO)).isNull();
        assertThat(AccountBalanceCalculator.calculate(BigDecimal.ZERO, BigDecimal.ZERO, null)).isNull();
    }
}
