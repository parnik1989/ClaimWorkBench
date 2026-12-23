package com.claimsworkbench.persistence;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "claim_notes", indexes = @Index(columnList = "claim_id"))
public class ClaimNoteEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private ClaimEntity claim;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private AdjusterEntity author;

    @Column(nullable = false, length = 4000)
    private String content;

    @org.hibernate.annotations.CreationTimestamp
    @Column(nullable = false)
    private Instant createdAt;

    protected ClaimNoteEntity() {}

    public ClaimNoteEntity(ClaimEntity claim,
            AdjusterEntity author,
            String content) {
        this.claim = claim;
        this.author = author;
        this.content = content;
    }

    public Long getId() { return id; }
    public ClaimEntity getClaim() { return claim; }
    public AdjusterEntity getAuthor() { return author; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
}
