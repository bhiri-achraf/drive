package com.drive.drive.invitation;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.BadRequestException;
import com.drive.drive.common.exception.ConflictException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.security.Tokens;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.permission.ItemPermissionEntity;
import com.drive.drive.permission.ItemPermissionRepository;
import com.drive.drive.user.UserEntity;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Sharing = invite -> the person accepts -> a permission is created.
 * PENDING -> ACCEPTED | DECLINED | REVOKED (by the owner). Expired = PENDING with expires_at in the past.
 * The invitation can target an email with no account yet: it shows up in "my invitations" once they register.
 */
@Service
@Transactional(readOnly = true)
public class InvitationService {

    private final InvitationRepository invitationRepository;
    private final ItemPermissionRepository permissionRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;
    private final ActivityService activityService;
    private final Duration validity;

    public InvitationService(InvitationRepository invitationRepository, ItemPermissionRepository permissionRepository,
                             UserRepository userRepository, AccessService accessService,
                             ActivityService activityService, @Value("${app.invitation-days}") long days) {
        this.invitationRepository = invitationRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.accessService = accessService;
        this.activityService = activityService;
        this.validity = Duration.ofDays(days);
    }

    @Transactional
    public InvitationResponse invite(Long userId, Long itemId, InviteRequest request) {
        ItemEntity item = accessService.require(userId, itemId, Access.OWNER);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        UserEntity invitee = userRepository.findByEmail(email).orElse(null);

        if (invitee != null && invitee.getId().equals(item.getOwner().getId())) {
            throw new BadRequestException("You already own this item");
        }
        if (invitee != null && permissionRepository.existsByItemIdAndUserId(itemId, invitee.getId())) {
            throw new ConflictException("This person already has access: change their role instead");
        }
        // one open invitation per person and item (the database index says the same)
        invitationRepository.findByItemIdAndEmailAndStatus(itemId, email, InvitationStatus.PENDING)
                .ifPresent(old -> {
                    if (old.getExpiresAt().isAfter(Instant.now())) {
                        throw new ConflictException("This person already has a pending invitation");
                    }
                    old.setStatus(InvitationStatus.REVOKED); // expired: replace it
                    invitationRepository.flush();
                });

        InvitationEntity invitation = new InvitationEntity();
        invitation.setItem(item);
        invitation.setEmail(email);
        invitation.setInvitee(invitee);
        invitation.setRole(request.role());
        // the token would go in an email link ("accept without logging in"); only its hash is stored.
        // Sending emails is not built yet: registered users accept from their notifications
        invitation.setTokenHash(Tokens.sha256(Tokens.newToken()));
        invitation.setInvitedBy(userRepository.getReferenceById(userId));
        invitation.setExpiresAt(Instant.now().plus(validity));
        invitationRepository.save(invitation);

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.INVITATION_SENT,
                Map.of("email", email, "role", request.role().name()));
        activityService.notifyInvitation(event, invitee == null ? null : invitee.getId(), invitation);
        return InvitationResponse.from(invitation);
    }

    public List<InvitationResponse> pendingForItem(Long userId, Long itemId) {
        accessService.require(userId, itemId, Access.OWNER);
        return invitationRepository.findByItemIdAndStatusOrderByCreatedAt(itemId, InvitationStatus.PENDING)
                .stream().map(InvitationResponse::from).toList();
    }

    public PageResponse<InvitationResponse> mine(Long userId, int page, int size) {
        UserEntity me = userRepository.findById(userId).orElseThrow();
        return PageResponse.from(invitationRepository
                .findPendingFor(userId, me.getEmail(), Instant.now(),
                        Paging.of(page, size, null, Map.of(), Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(InvitationResponse::from));
    }

    @Transactional
    public ItemResponse accept(Long userId, Long invitationId) {
        UserEntity me = userRepository.findById(userId).orElseThrow();
        InvitationEntity invitation = openInvitationFor(me, invitationId);
        ItemEntity item = invitation.getItem();

        // already some access (given again after a removal...): keep one row, with the invited role
        ItemPermissionEntity permission = permissionRepository.findByItemIdAndUserId(item.getId(), userId)
                .orElseGet(ItemPermissionEntity::new);
        permission.setItem(item);
        permission.setUser(me);
        permission.setRole(invitation.getRole());
        permission.setGrantedBy(invitation.getInvitedBy());
        permission.setExpiresAt(null);
        permissionRepository.save(permission);

        invitation.setInvitee(me);
        invitation.setStatus(InvitationStatus.ACCEPTED);

        ActivityEventEntity event = activityService.record(userId, item, ActivityType.INVITATION_ACCEPTED,
                Map.of("role", invitation.getRole().name()));
        activityService.notify(event, List.of(invitation.getInvitedBy().getId(), item.getOwner().getId()));
        return ItemResponse.from(item);
    }

    @Transactional
    public void decline(Long userId, Long invitationId) {
        UserEntity me = userRepository.findById(userId).orElseThrow();
        InvitationEntity invitation = openInvitationFor(me, invitationId);
        invitation.setInvitee(me);
        invitation.setStatus(InvitationStatus.DECLINED);

        ActivityEventEntity event = activityService.record(userId, invitation.getItem(),
                ActivityType.INVITATION_DECLINED, null);
        activityService.notify(event, List.of(invitation.getInvitedBy().getId()));
    }

    // the owner takes back an invitation that wasn't answered yet
    @Transactional
    public void revoke(Long userId, Long invitationId) {
        InvitationEntity invitation = invitationRepository.findById(invitationId)
                .orElseThrow(() -> new NotFoundException("Invitation not found"));
        accessService.require(userId, invitation.getItem(), Access.OWNER);
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new ConflictException("This invitation was already " + invitation.getStatus());
        }
        invitation.setStatus(InvitationStatus.REVOKED);
    }

    // mine, still PENDING, not expired. Someone else's invitation is a 404: its id tells nothing
    private InvitationEntity openInvitationFor(UserEntity me, Long invitationId) {
        InvitationEntity invitation = invitationRepository.findById(invitationId)
                .filter(i -> (i.getInvitee() != null && i.getInvitee().getId().equals(me.getId()))
                        || i.getEmail().equals(me.getEmail()))
                .orElseThrow(() -> new NotFoundException("Invitation not found"));
        if (invitation.getStatus() != InvitationStatus.PENDING) {
            throw new ConflictException("This invitation was already " + invitation.getStatus());
        }
        if (invitation.getExpiresAt().isBefore(Instant.now())) {
            throw new ConflictException("This invitation has expired");
        }
        return invitation;
    }
}
