package com.claimsworkbench.persistence;

import com.claimsworkbench.model.ClaimStatus;
import com.claimsworkbench.model.ClaimType;
import com.claimsworkbench.model.Priority;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ClaimPersistenceTest {
    @PersistenceContext
    EntityManager em;
    final LocalDate date = LocalDate.of(2026, 12, 23);
    final AdjusterEntity adjuster = new AdjusterEntity("Test Adjuster", "test@example.org");
    ClaimEntity claim;

    @BeforeEach
    void createClaim() {
        em.persist(adjuster);
        claim = new ClaimEntity("CLM-1", "POL-1", "Test Claimant", ClaimType.MOTOR, null,
                date, date, ClaimStatus.APPROVED, Priority.HIGH, adjuster, new BigDecimal("10000.50"));
        em.persist(claim);
    }

    @Test
    void reloadsAllFiveTables() {
        var payment = new PaymentEntity(claim, new BigDecimal("500.25"), date, "REF", UUID.randomUUID());
        var note = new ClaimNoteEntity(claim, adjuster, "Reviewed");
        var activity = new ClaimActivityEntity(claim, adjuster, "STATUS_CHANGED",
                "UNDER_REVIEW", "APPROVED", null);
        em.persist(payment);
        em.persist(note);
        em.persist(activity);
        em.flush();
        em.clear();

        var saved = em.find(ClaimEntity.class, claim.getId());
        assertThat(saved.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        assertThat(saved.getEstimatedTotalCost()).isEqualTo(new BigDecimal("10000.50"));
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.getAdjuster().getName()).isEqualTo("Test Adjuster");
        var paid = em.find(PaymentEntity.class, payment.getId());
        assertThat(paid.getClaim()).isSameAs(saved);
        assertThat(paid.getAmount()).isEqualTo(new BigDecimal("500.25"));
        assertThat(em.find(ClaimNoteEntity.class, note.getId()).getAuthor()).isSameAs(saved.getAdjuster());
        assertThat(em.find(ClaimActivityEntity.class, activity.getId()).getClaim()).isSameAs(saved);
    }

    @Test
    void rejectsDuplicatePaymentKey() {
        var key = UUID.randomUUID();
        em.persist(new PaymentEntity(claim, BigDecimal.ONE, date, "A", key));
        assertThatThrownBy(() -> {
            em.persist(new PaymentEntity(claim, BigDecimal.ONE, date, "B", key));
            em.flush();
        }).hasRootCauseInstanceOf(java.sql.SQLIntegrityConstraintViolationException.class);
    }

    @Test
    void rejectsZeroPayment() {
        assertThatThrownBy(() -> {
            em.persist(new PaymentEntity(claim, BigDecimal.ZERO, date, "A", UUID.randomUUID()));
            em.flush();
        }).hasRootCauseInstanceOf(java.sql.SQLIntegrityConstraintViolationException.class);
    }
}
