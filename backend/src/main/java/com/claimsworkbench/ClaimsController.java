package com.claimsworkbench;

import com.claimsworkbench.api.ClaimsApi;
import com.claimsworkbench.model.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.*;
import jakarta.validation.ConstraintViolationException;

@RestController
class ClaimsController implements ClaimsApi {
    @InitBinder
    void bindClaimType(org.springframework.web.bind.WebDataBinder binder) {
        binder.registerCustomEditor(ClaimType.class, new java.beans.PropertyEditorSupport() {
            @Override
            public void setAsText(String text) { setValue(ClaimType.fromValue(text)); }
        });
    }

    private final ClaimQuery query;
    private final ClaimOperations operations;

    ClaimsController(ClaimQuery query, ClaimOperations operations) {
        this.query = query;
        this.operations = operations;
    }

    public ResponseEntity<ClaimPage> listClaims(String search, ClaimStatus status, Priority priority,
            ClaimType claimType, String sort, Integer page, Integer size) {
        return ResponseEntity.ok(query.list(search, status, priority, claimType, sort, page, size));
    }

    public ResponseEntity<Claim> getClaim(Long id) {
        return ResponseEntity.ok(operations.getClaim(id));
    }

    public ResponseEntity<List<ClaimActivity>> listActivities(Long id) {
        return ResponseEntity.ok(operations.listActivities(id));
    }

    public ResponseEntity<List<ClaimNote>> listNotes(Long id) {
        return ResponseEntity.ok(operations.listNotes(id));
    }

    public ResponseEntity<List<Payment>> listPayments(Long id) {
        return ResponseEntity.ok(operations.listPayments(id));
    }

    public ResponseEntity<Claim> addNote(Long id, NoteRequest request) {
        return ResponseEntity.ok(operations.addNote(id, request));
    }

    public ResponseEntity<Claim> transition(Long id, TransitionRequest request) {
        return ResponseEntity.ok(operations.transition(id, request));
    }

    public ResponseEntity<Claim> reviseEstimate(Long id, EstimateRequest request) {
        return ResponseEntity.ok(operations.reviseEstimate(id, request));
    }

    public ResponseEntity<Claim> recordPayment(Long id, UUID key, PaymentRequest request) {
        return ResponseEntity.ok(operations.recordPayment(id, key, request));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ProblemDetail problem(ResponseStatusException ex) {
        return ProblemDetail.forStatusAndDetail(ex.getStatusCode(), ex.getReason());
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class,
                       jakarta.persistence.OptimisticLockException.class})
    ProblemDetail conflict() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Conflicting update. Refresh and review.");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ProblemDetail invalid() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Check request parameters");
    }
}
