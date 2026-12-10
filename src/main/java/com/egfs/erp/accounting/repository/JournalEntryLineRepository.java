package com.egfs.erp.accounting.repository;

import com.egfs.erp.accounting.domain.JournalEntryLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JournalEntryLineRepository extends JpaRepository<JournalEntryLine, Long> {

    List<JournalEntryLine> findByJournalEntryIdOrderByLineNumber(Long journalEntryId);
}
