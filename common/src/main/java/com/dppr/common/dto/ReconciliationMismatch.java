package com.dppr.common.dto;

import com.dppr.common.enums.MismatchType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconciliationMismatch {
    private UUID transactionId;
    private MismatchType mismatchType;
    private String details;
}
