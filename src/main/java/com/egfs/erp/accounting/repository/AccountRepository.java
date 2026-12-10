package com.egfs.erp.accounting.repository;

import com.egfs.erp.accounting.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long>, JpaSpecificationExecutor<Account> {

    long countByGroupId(Long groupId);

    long countByGroupIdAndActiveTrue(Long groupId);

    long countByGroupIdAndDetailAccountTrue(Long groupId);

    Optional<Account> findByGroupIdAndAccountNumber(Long groupId, Long accountNumber);

    boolean existsByGroupIdAndAccountNumber(Long groupId, Long accountNumber);

    List<Account> findAllByGroupIdOrderByAccountNumber(Long groupId);

    List<Account> findByGroupIdAndFatherNumberOrderByAccountNumber(Long groupId, Long fatherNumber);

    @Query("select a.accountType as code, count(a) as total from Account a "
            + "where a.groupId = :groupId group by a.accountType order by a.accountType")
    List<AccountTypeCount> countByType(@Param("groupId") Long groupId);
}
