package com.claimsworkbench.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "claim_activities", indexes = @Index(columnList = "claim_id"))
public class ClaimActivityEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private ClaimEntity claim;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false)
    private AdjusterEntity actor;

    @Column(nullable = false, length = 60)
    private String action;

    @Column(length = 255)
    private String previousValue;

    @Column(length = 255)
    private String newValue;

    @Column(length = 1000)
    private String reason;

    @org.hibernate.annotations.CreationTimestamp
    @Column(nullable = false)
    private Instant createdAt;

    protected ClaimActivityEntity() {}

    public ClaimActivityEntity(ClaimEntity claim,
            AdjusterEntity actor,
            String action,
            String previousValue,
            String newValue,
            String reason) {
        this.claim = claim;
        this.actor = actor;
        this.action = action;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.reason = reason;
    }

    public Long getId() { return id; }
    public ClaimEntity getClaim() { return claim; }
    public AdjusterEntity getActor() { return actor; }
    public String getAction() { return action; }
    public String getPreviousValue() { return previousValue; }
    public String getNewValue() { return newValue; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
