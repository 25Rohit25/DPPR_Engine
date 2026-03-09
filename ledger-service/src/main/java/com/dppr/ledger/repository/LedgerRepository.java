package com.dppr.ledger.repository;

import com.dppr.common.enums.EntryType;
import com.dppr.ledger.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface LedgerRepository extends JpaRepository<LedgerEntry, UUID> {

    List<LedgerEntry> findByTransactionId(UUID transactionId);

    boolean existsByTransactionId(UUID transactionId);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.accountId = :accountId AND l.entryType = :entryType")
    BigDecimal sumByAccountIdAndEntryType(@Param("accountId") UUID accountId, @Param("entryType") EntryType entryType);

    @Query("SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntry l WHERE l.transactionId = :transactionId AND l.entryType = :entryType")
    BigDecimal sumByTransactionIdAndEntryType(@Param("transactionId") UUID transactionId,
            @Param("entryType") EntryType entryType);
}
