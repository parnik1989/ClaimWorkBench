package com.claimsworkbench.persistence;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "payments", indexes = @Index(columnList = "claim_id"))
public class PaymentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private ClaimEntity claim;

    @Column(nullable = false, precision = 19, scale = 2, check = @CheckConstraint(constraint = "amount > 0"))
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate paymentDate;

    @Column(nullable = false, length = 100)
    private String reference;

    @Column(nullable = false, unique = true)
    private UUID idempotencyKey;

    protected PaymentEntity() {}

    public PaymentEntity(ClaimEntity claim,
            BigDecimal amount,
            LocalDate paymentDate,
            String reference,
            UUID idempotencyKey) {
        this.claim = claim;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.reference = reference;
        this.idempotencyKey = idempotencyKey;
    }

    public Long getId() { return id; }
    public ClaimEntity getClaim() { return claim; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getReference() { return reference; }
    public UUID getIdempotencyKey() { return idempotencyKey; }
}
