package com.drive.drive.invitation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface InvitationRepository extends JpaRepository<InvitationEntity, Long> {

    Optional<InvitationEntity> findByItemIdAndEmailAndStatus(Long itemId, String email, InvitationStatus status);

    List<InvitationEntity> findByItemIdAndStatusOrderByCreatedAt(Long itemId, InvitationStatus status);

    // mine: sent to my account, or to my email before I had an account.
    // "left join": invitee is null for those, and a plain i.invitee.id would drop them
    @Query("""
            select i from InvitationEntity i left join i.invitee u
            where (u.id = :userId or i.email = :email)
              and i.status = com.drive.drive.invitation.InvitationStatus.PENDING
              and i.expiresAt > :now""")
    Page<InvitationEntity> findPendingFor(Long userId, String email, Instant now, Pageable pageable);
}
