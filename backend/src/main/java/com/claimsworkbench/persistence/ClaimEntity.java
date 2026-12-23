package com.claimsworkbench.persistence;

import jakarta.persistence.*;
import com.claimsworkbench.model.ClaimType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import com.claimsworkbench.model.ClaimStatus;
import com.claimsworkbench.model.Priority;

@Entity
@Table(name = "claims", indexes = @Index(columnList = "adjuster_id, status"))
public class ClaimEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40, unique = true)
    private String claimNumber;

    @Column(nullable = false, length = 40)
    private String policyNumber;

    @Column(nullable = false, length = 120)
    private String claimantName;

    @Column(nullable = false, length = 60)
    @Enumerated(EnumType.STRING)
    private ClaimType claimType;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private LocalDate incidentDate;

    @Column(nullable = false)
    private LocalDate reportedDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ClaimStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adjuster_id", nullable = false)
    private AdjusterEntity adjuster;

    @Column(nullable = false, precision = 19, scale = 2, check = @CheckConstraint(constraint = "estimated_total_cost >= 0"))
    private BigDecimal estimatedTotalCost;

    @org.hibernate.annotations.Formula("(select coalesce(sum(p.amount), 0.00) from payments p where p.claim_id = id)")
    private BigDecimal totalPaid;

    public BigDecimal getTotalPaid() { return totalPaid; }
    public void changeStatus(ClaimStatus status) { this.status = status; }
    public void reviseEstimate(BigDecimal estimate) { estimatedTotalCost = estimate; }
    public void touch() { updatedAt = Instant.now(); }

    @Version
    @Column(nullable = false)
    private long version;

    @org.hibernate.annotations.UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    protected ClaimEntity() {}

    public ClaimEntity(String claimNumber,
            String policyNumber,
            String claimantName,
            ClaimType claimType,
            String description,
            LocalDate incidentDate,
            LocalDate reportedDate,
            ClaimStatus status,
            Priority priority,
            AdjusterEntity adjuster,
            BigDecimal estimatedTotalCost) {
        this.claimNumber = claimNumber;
        this.policyNumber = policyNumber;
        this.claimantName = claimantName;
        this.claimType = claimType;
        this.description = description;
        this.incidentDate = incidentDate;
        this.reportedDate = reportedDate;
        this.status = status;
        this.priority = priority;
        this.adjuster = adjuster;
        this.estimatedTotalCost = estimatedTotalCost;
    }

    public Long getId() { return id; }
    public String getClaimNumber() { return claimNumber; }
    public String getPolicyNumber() { return policyNumber; }
    public String getClaimantName() { return claimantName; }
    public ClaimType getClaimType() { return claimType; }
    public String getDescription() { return description; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public LocalDate getReportedDate() { return reportedDate; }
    public ClaimStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public AdjusterEntity getAdjuster() { return adjuster; }
    public BigDecimal getEstimatedTotalCost() { return estimatedTotalCost; }
    public long getVersion() { return version; }
    public Instant getUpdatedAt() { return updatedAt; }
}
