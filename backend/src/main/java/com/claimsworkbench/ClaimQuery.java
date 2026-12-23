package com.claimsworkbench;

import com.claimsworkbench.model.*;
import com.claimsworkbench.persistence.ClaimEntity;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Service
class ClaimQuery {
    private final EntityManager em;

    ClaimQuery(EntityManager em) { this.em = em; }

    private static final Map<String,String> COLUMNS = Map.of(
            "claimNumber", "c.claimNumber", "claimantName", "c.claimantName",
            "status", "c.status", "claimType", "c.claimType", "priority", "c.priority",
            "outstandingLiability", "(c.estimatedTotalCost - c.totalPaid)",
            "reportedDate", "c.reportedDate", "updatedAt", "c.updatedAt");

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ClaimPage list(String search, ClaimStatus status, Priority priority, ClaimType type,
                          String sort, int page, int size) {
        String[] order = sort.split(",", -1);
        if (order.length != 2 || !COLUMNS.containsKey(order[0]) ||
                !Set.of("asc","desc").contains(order[1]) || (long)page * size > Integer.MAX_VALUE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sort or page");
        String from = " from ClaimEntity c where 1=1";
        Map<String,Object> params = new HashMap<>();
        if (search != null && !search.isBlank()) {
            from += " and (locate(:q,lower(c.claimNumber))>0 or locate(:q,lower(c.policyNumber))>0 or locate(:q,lower(c.claimantName))>0)";
            params.put("q", search.trim().toLowerCase(Locale.ROOT));
        }
        if (type != null) { from += " and c.claimType=:type"; params.put("type",type); }
        if (status != null) { from += " and c.status=:status"; params.put("status",status); }
        if (priority != null) { from += " and c.priority=:priority"; params.put("priority",priority); }

        var totals = em.createQuery("""
                select count(c), count(c) filter (where c.status in (OPEN, UNDER_REVIEW, APPROVED)),
                count(c) filter (where c.status = UNDER_REVIEW),
                count(c) filter (where c.priority = HIGH and c.status in (OPEN, UNDER_REVIEW, APPROVED)),
                sum(c.estimatedTotalCost - c.totalPaid) filter (where c.status in (OPEN, UNDER_REVIEW, APPROVED))
                """ + from, Object[].class);
        var rows = em.createQuery("select c" + from + " order by " + COLUMNS.get(order[0]) + " " + order[1]
                + ", c.id", ClaimEntity.class);
        params.forEach((key,value) -> { totals.setParameter(key,value); rows.setParameter(key,value); });
        var t = totals.getSingleResult();
        int count = ((Long)t[0]).intValue();
        var exposure = t[4] == null ? BigDecimal.ZERO : (BigDecimal)t[4];
        var summary = new Summary(((Long)t[1]).intValue(), ((Long)t[2]).intValue(), ((Long)t[3]).intValue(),
                exposure.setScale(2).toPlainString());
        var items = rows.setFirstResult(page * size).setMaxResults(size).getResultList()
                .stream().map(ClaimView::map).toList();
        return new ClaimPage(items, summary, page, size, count, (count + size - 1)/size, OffsetDateTime.now());
    }
}
