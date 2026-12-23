package com.claimsworkbench;

import com.claimsworkbench.persistence.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

interface Claims extends JpaRepository<ClaimEntity, Long> {}
interface Adjusters extends JpaRepository<AdjusterEntity, Long> {}
interface Payments extends JpaRepository<PaymentEntity, Long> {
    Optional<PaymentEntity> findByIdempotencyKey(UUID key);
    List<PaymentEntity> findByClaimIdOrderByIdDesc(Long id);
}
interface Notes extends JpaRepository<ClaimNoteEntity, Long> {
    List<ClaimNoteEntity> findByClaimIdOrderByIdDesc(Long id);
}
interface Activities extends JpaRepository<ClaimActivityEntity, Long> {
    List<ClaimActivityEntity> findByClaimIdOrderByIdDesc(Long id);
}
