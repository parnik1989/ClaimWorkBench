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

    @Column(length = 120)
    private String repairerName;

    @Embeddable
    public record Attachment(String fileName, Long sizeBytes, String mediaType) {}

    @Embedded
    private Attachment attachment;

    @org.hibernate.annotations.CreationTimestamp
    @Column(nullable = false)
    private Instant createdAt;

    protected ClaimNoteEntity() {}

    public ClaimNoteEntity(ClaimEntity claim,
            AdjusterEntity author,
            String content) {
        this(claim, author, content, null, null);
    }

    public ClaimNoteEntity(ClaimEntity claim, AdjusterEntity author, String content,
                           String repairerName, Attachment attachment) {
        this.repairerName = repairerName;
        this.attachment = attachment;
        this.claim = claim;
        this.author = author;
        this.content = content;
    }

    public String getRepairerName() { return repairerName; }
    public Attachment getAttachment() { return attachment; }
    public Long getId() { return id; }
    public ClaimEntity getClaim() { return claim; }
    public AdjusterEntity getAuthor() { return author; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
}
