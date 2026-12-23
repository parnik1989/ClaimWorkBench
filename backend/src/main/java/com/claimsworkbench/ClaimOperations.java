package com.claimsworkbench;

import com.claimsworkbench.model.*;
import com.claimsworkbench.persistence.*;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
class ClaimOperations {
    private final Claims claims;
    private final Payments payments;
    private final Notes notes;
    private final Activities activities;
    private final EntityManager em;

    ClaimOperations(Claims claims, Payments payments, Notes notes, Activities activities, EntityManager em) {
        this.claims = claims;
        this.payments = payments;
        this.notes = notes;
        this.activities = activities;
        this.em = em;
    }

    private ClaimEntity load(Long id) {
        return claims.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Claim not found"));
    }

    private ClaimEntity edit(Long id, long version, String action) {
        var c = load(id);
        if (c.getVersion() != version)
            throw new ResponseStatusException(CONFLICT, "Claim changed. Refresh and review before submitting.");
        require(ClaimView.actions(c).contains(action), "Action unavailable for this claim");
        return c;
    }

    private void require(boolean valid, String message) {
        if (!valid) throw new ResponseStatusException(UNPROCESSABLE_CONTENT, message);
    }

    private Claim save(ClaimEntity c, String action, String before, String after, String reason) {
        c.touch();
        activities.save(new ClaimActivityEntity(c, c.getAdjuster(), action, before, after, reason));
        em.flush();
        em.refresh(c);
        return ClaimView.map(c);
    }

    public Claim transition(Long id, TransitionRequest request) {
        var next = request.getTargetStatus();
        var c = edit(id, request.getVersion(), next.name());
        var previous = c.getStatus();
        if (next == ClaimStatus.REJECTED) {
            require(request.getReason() != null && !request.getReason().isBlank(), "Enter a rejection reason");
            activities.save(new ClaimActivityEntity(c, c.getAdjuster(), "RELEASE_ESTIMATE",
                    c.getEstimatedTotalCost().toPlainString(), "0.00", request.getReason()));
            c.reviseEstimate(BigDecimal.ZERO);
        }
        c.changeStatus(next);
        return save(c, "STATUS_CHANGED", previous.name(), next.name(), request.getReason());
    }

    public Claim reviseEstimate(Long id, EstimateRequest request) {
        var c = edit(id, request.getVersion(), "REVISE_ESTIMATE");
        var next = new BigDecimal(request.getEstimatedTotalCost());
        require(!request.getReason().isBlank(), "Enter a reason");
        require(next.compareTo(c.getTotalPaid()) >= 0, "Estimate cannot be below total paid");
        var old = c.getEstimatedTotalCost();
        c.reviseEstimate(next);
        return save(c, "REVISE_ESTIMATE", old.toPlainString(), next.toPlainString(), request.getReason());
    }

    public Claim recordPayment(Long id, UUID key, PaymentRequest request) {
        var amount = new BigDecimal(request.getAmount());
        var existing = payments.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            var p = existing.get();
            if (!p.getClaim().getId().equals(id) || p.getAmount().compareTo(amount) != 0 ||
                    !p.getReference().equals(request.getReference()) || !p.getPaymentDate().equals(request.getPaymentDate()))
                throw new ResponseStatusException(CONFLICT, "Payment key already used with different data");
            return ClaimView.map(load(id));
        }
        var c = edit(id, request.getVersion(), "RECORD_PAYMENT");
        require(!request.getReference().isBlank(), "Enter a payment reference");
        require(amount.signum() > 0 && amount.compareTo(ClaimView.outstanding(c)) <= 0,
                "Payment must be positive and within outstanding liability");
        payments.save(new PaymentEntity(c, amount, request.getPaymentDate(), request.getReference(), key));
        return save(c, "RECORD_PAYMENT", null, amount.toPlainString(), request.getReference());
    }

    public Claim addNote(Long id, NoteRequest request) {
        var c = edit(id, request.getVersion(), "ADD_NOTE");
        require(!request.getContent().isBlank(), "Enter a note");
        var repairer = request.getRepairerName();
        require(repairer == null || !repairer.isBlank(), "Enter a repairer name or omit it");
        var file = request.getAttachment();
        require(file == null || !file.getFileName().isBlank(), "Enter a file name");
        var attachment = file == null ? null : new ClaimNoteEntity.Attachment(
                file.getFileName(), file.getSizeBytes(), file.getMediaType());
        notes.save(new ClaimNoteEntity(c, c.getAdjuster(), request.getContent(), repairer, attachment));
        return save(c, "ADD_NOTE", null, file == null ? null : file.getFileName(), repairer);
    }

    public Claim getClaim(Long id) { return ClaimView.map(load(id)); }

    public List<Payment> listPayments(Long id) {
        load(id);
        return payments.findByClaimIdOrderByIdDesc(id).stream().map(p -> new Payment(p.getId(), id,
                p.getAmount().toPlainString(), p.getPaymentDate(), p.getReference())).toList();
    }

    public List<ClaimNote> listNotes(Long id) {
        load(id);
        return notes.findByClaimIdOrderByIdDesc(id).stream().map(n -> {
            var note = new ClaimNote(n.getId(), id, n.getAuthor().getId(), n.getContent(),
                    n.getCreatedAt().atOffset(ZoneOffset.UTC)).repairerName(n.getRepairerName());
            var file = n.getAttachment();
            if (file != null) {
                note.attachment(new AttachmentMetadata(file.fileName(), file.sizeBytes()).mediaType(file.mediaType()));
            }
            return note;
        }).toList();
    }

    public List<ClaimActivity> listActivities(Long id) {
        load(id);
        return activities.findByClaimIdOrderByIdDesc(id).stream().map(a -> new ClaimActivity(a.getId(), id,
                a.getActor().getId(), a.getAction(), a.getCreatedAt().atOffset(ZoneOffset.UTC))
                .previousValue(a.getPreviousValue()).newValue(a.getNewValue()).reason(a.getReason())).toList();
    }
}
