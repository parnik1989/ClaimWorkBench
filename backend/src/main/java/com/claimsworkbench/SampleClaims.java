package com.claimsworkbench;

import com.claimsworkbench.model.*;
import com.claimsworkbench.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class SampleClaims implements ApplicationRunner {
    private final Claims claims;
    private final Adjusters adjusters;
    private final Payments payments;
    private final Activities activities;

    SampleClaims(Claims claims, Adjusters adjusters, Payments payments, Activities activities) {
        this.claims = claims;
        this.adjusters = adjusters;
        this.payments = payments;
        this.activities = activities;
    }

    @Transactional
    public void run(ApplicationArguments args) {
        if (claims.count() > 0) return;
        var owner = adjusters.save(new AdjusterEntity("Meera Shah", "meera@example.org"));
        String[] names = {"Amit Sharma","Priya Rao","Neha Patel","Dev Singh","Sara Khan","Anil Kumar",
                "Kiran Das","Arjun Roy","Leela Nair","Kabir Jain","Isha Gupta","Ravi Bose"};
        String[] types = {"Motor", "Property", "Health"};
        var stages = ClaimStatus.values();
        for (int i = 0; i < names.length; i++) {
            var status = i < 6 ? stages[i] : stages[i % 3];
            var date = LocalDate.now().minusDays(20 - i);
            boolean rejected = status == ClaimStatus.REJECTED;
            var cost = BigDecimal.valueOf(rejected ? 0 : 50000 + i * 25000L);
            var claim = claims.save(new ClaimEntity("CLM-" + (1001+i), "POL-" + (3100+i), names[i],
                    types[(i+i/3)%3], "Sample loss reported for assessment.", date, date.plusDays(1),
                    status, Priority.values()[(i+i/3)%3], owner, cost));
            activities.save(new ClaimActivityEntity(claim, owner, "IMPORTED", null, status.name(), null));
            if (status == ClaimStatus.APPROVED || status == ClaimStatus.SETTLED || status == ClaimStatus.CLOSED) {
                var paid = status == ClaimStatus.APPROVED ? BigDecimal.valueOf(25000) : cost;
                payments.save(new PaymentEntity(claim, paid, date.plusDays(3), "REC-" + i, UUID.randomUUID()));
            }
        }
    }
}
