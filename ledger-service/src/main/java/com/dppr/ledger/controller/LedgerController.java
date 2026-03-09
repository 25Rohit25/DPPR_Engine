package com.dppr.ledger.controller;

import com.dppr.ledger.entity.LedgerEntry;
import com.dppr.ledger.service.LedgerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ledger")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService ledgerService;

    @GetMapping("/{transactionId}")
    public ResponseEntity<List<LedgerEntry>> getLedgerEntries(@PathVariable UUID transactionId) {
        List<LedgerEntry> entries = ledgerService.getEntriesByTransactionId(transactionId);

        if (entries.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(entries);
    }
}
