package com.claimsworkbench;

import com.claimsworkbench.model.*;
import com.claimsworkbench.persistence.ClaimEntity;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.*;
import static com.claimsworkbench.model.ClaimStatus.*;

final class ClaimView {
    static BigDecimal outstanding(ClaimEntity c) {
        return c.getEstimatedTotalCost().subtract(c.getTotalPaid());
    }

    static List<String> actions(ClaimEntity c) {
        var actions = new ArrayList<String>();
        switch (c.getStatus()) {
            case OPEN -> actions.add(UNDER_REVIEW.name());
            case UNDER_REVIEW -> actions.addAll(List.of(APPROVED.name(), REJECTED.name()));
            case APPROVED -> actions.add(outstanding(c).signum() == 0 ? SETTLED.name() : "RECORD_PAYMENT");
            case REJECTED, SETTLED -> { return List.of(CLOSED.name()); }
            case CLOSED -> { return List.of(); }
        }
        actions.addAll(List.of("REVISE_ESTIMATE", "ADD_NOTE"));
        return actions;
    }

    static Claim map(ClaimEntity c) {
        var a = c.getAdjuster();
        var amounts = new ClaimFinancials(c.getEstimatedTotalCost().toPlainString(),
                c.getTotalPaid().setScale(2).toPlainString(), outstanding(c).setScale(2).toPlainString());
        return new Claim(c.getId(), c.getClaimNumber(), c.getPolicyNumber(), c.getClaimantName(),
                c.getClaimType(), c.getIncidentDate(), c.getReportedDate(), c.getStatus(), c.getPriority(),
                new Adjuster(a.getId(), a.getName(), a.getEmail()), amounts, c.getVersion(), actions(c),
                c.getUpdatedAt().atOffset(ZoneOffset.UTC)).description(c.getDescription());
    }
}
