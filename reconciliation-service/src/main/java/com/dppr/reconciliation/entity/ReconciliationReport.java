package com.dppr.reconciliation.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_reports")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconciliationReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @CreationTimestamp
    @Column(name = "generated_at", nullable = false, updatable = false)
    private OffsetDateTime generatedAt;

    @Column(name = "mismatch_count", nullable = false)
    private Integer mismatchCount;

    // Use Hibernate 6 explicit JSON capability
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "report_summary", columnDefinition = "jsonb")
    private String reportSummary;
}
