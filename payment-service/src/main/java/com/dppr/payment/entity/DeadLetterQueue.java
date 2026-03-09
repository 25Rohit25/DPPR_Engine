package com.dppr.payment.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "dead_letter_queue")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeadLetterQueue {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // JPA Relationship backwards to Payment
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id", referencedColumnName = "id", nullable = false)
    private Payment payment;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @CreationTimestamp
    @Column(name = "failed_at", nullable = false, updatable = false)
    private OffsetDateTime failedAt;
}
