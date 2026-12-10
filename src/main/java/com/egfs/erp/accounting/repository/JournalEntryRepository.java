package com.egfs.erp.accounting.repository;

import com.egfs.erp.accounting.domain.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {

    List<JournalEntry> findAllByGroupIdOrderByJournalNumberDesc(Long groupId);

    Optional<JournalEntry> findByGroupIdAndJournalNumber(Long groupId, Long journalNumber);

    boolean existsByGroupIdAndJournalNumber(Long groupId, Long journalNumber);

    @Query("select max(j.journalNumber) from JournalEntry j where j.groupId = :groupId")
    Optional<Long> maxJournalNumberByGroupId(@Param("groupId") Long groupId);

    @Query("select distinct j from JournalEntry j left join fetch j.lines l left join fetch l.account where j.groupId = :groupId order by j.journalNumber desc")
    List<JournalEntry> findAllByGroupIdWithLines(@Param("groupId") Long groupId);

    @Query("select distinct j from JournalEntry j left join fetch j.lines l left join fetch l.account where j.groupId = :groupId and j.journalNumber = :journalNumber")
    Optional<JournalEntry> findByGroupIdAndJournalNumberWithLines(@Param("groupId") Long groupId,
                                                                  @Param("journalNumber") Long journalNumber);
}
