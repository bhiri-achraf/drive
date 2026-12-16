package com.drive.drive.invitation;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.item.ItemResponse;
import com.drive.drive.security.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;

    // ---- the owner's side ----

    @PostMapping("/items/{id}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public InvitationResponse invite(@CurrentUserId Long userId, @PathVariable Long id,
                                     @Valid @RequestBody InviteRequest request) {
        return invitationService.invite(userId, id, request);
    }

    @GetMapping("/items/{id}/invitations")
    public List<InvitationResponse> pendingForItem(@CurrentUserId Long userId, @PathVariable Long id) {
        return invitationService.pendingForItem(userId, id);
    }

    @DeleteMapping("/invitations/{invitationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@CurrentUserId Long userId, @PathVariable Long invitationId) {
        invitationService.revoke(userId, invitationId);
    }

    // ---- the invited person's side ----

    @GetMapping("/me/invitations")
    public PageResponse<InvitationResponse> mine(@CurrentUserId Long userId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return invitationService.mine(userId, page, size);
    }

    @PostMapping("/invitations/{invitationId}/accept")
    public ItemResponse accept(@CurrentUserId Long userId, @PathVariable Long invitationId) {
        return invitationService.accept(userId, invitationId);
    }

    @PostMapping("/invitations/{invitationId}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@CurrentUserId Long userId, @PathVariable Long invitationId) {
        invitationService.decline(userId, invitationId);
    }
}
