package com.egfs.erp.organization.repository;

import com.egfs.erp.organization.domain.BusinessGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BusinessGroupRepository extends JpaRepository<BusinessGroup, Long> {

    List<BusinessGroup> findAllByOrderByNameAsc();
}
