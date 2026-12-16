package com.drive.drive.activity;

import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.invitation.InvitationEntity;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.notification.NotificationEntity;
import com.drive.drive.notification.NotificationRepository;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

// writes the history ("who did what") and the notifications that come from it.
// Always called inside the caller's transaction: if the action fails, its event disappears with it
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActivityService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "id");

    private final ActivityEventRepository eventRepository;
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;

    @Transactional
    public ActivityEventEntity record(Long actorId, ItemEntity item, ActivityType type, Map<String, Object> details) {
        ActivityEventEntity event = new ActivityEventEntity();
        event.setActor(actorId == null ? null : userRepository.getReferenceById(actorId));
        event.setItem(item);
        event.setItemName(item.getName());
        event.setType(type);
        event.setDetails(details == null || details.isEmpty() ? null : details);
        return eventRepository.save(event);
    }

    // for an item that is about to disappear: the event keeps only its name
    @Transactional
    public ActivityEventEntity recordWithoutItem(Long actorId, String itemName, ActivityType type, Map<String, Object> details) {
        ActivityEventEntity event = new ActivityEventEntity();
        event.setActor(actorId == null ? null : userRepository.getReferenceById(actorId));
        event.setItemName(itemName);
        event.setType(type);
        event.setDetails(details);
        return eventRepository.save(event);
    }

    // one notification per person, never to the person who did the action
    @Transactional
    public void notify(ActivityEventEntity event, Collection<Long> recipientIds) {
        Long actorId = event.getActor() == null ? null : event.getActor().getId();
        Set<Long> unique = new LinkedHashSet<>(recipientIds);
        unique.remove(null);
        unique.remove(actorId);
        for (Long recipientId : unique) {
            save(event, recipientId, null);
        }
    }

    @Transactional
    public void notifyInvitation(ActivityEventEntity event, Long recipientId, InvitationEntity invitation) {
        Long actorId = event.getActor() == null ? null : event.getActor().getId();
        if (recipientId != null && !Objects.equals(recipientId, actorId)) {
            save(event, recipientId, invitation);
        }
    }

    // the most common case: tell the owner when someone else changed their item
    @Transactional
    public void notifyOwner(ActivityEventEntity event, ItemEntity item) {
        notify(event, Set.of(item.getOwner().getId()));
    }

    public PageResponse<ActivityResponse> itemActivity(Long userId, Long itemId, int page, int size) {
        accessService.require(userId, itemId, Access.VIEWER);
        return PageResponse.from(eventRepository
                .findByItemId(itemId, Paging.of(page, size, null, Map.of(), NEWEST_FIRST))
                .map(ActivityResponse::from));
    }

    public PageResponse<ActivityResponse> feed(Long userId, int page, int size) {
        return PageResponse.from(eventRepository
                .findFeed(userId, Paging.of(page, size, null, Map.of(), NEWEST_FIRST))
                .map(ActivityResponse::from));
    }

    private void save(ActivityEventEntity event, Long recipientId, InvitationEntity invitation) {
        NotificationEntity n = new NotificationEntity();
        n.setRecipient(userRepository.getReferenceById(recipientId));
        n.setActivityEvent(event);
        n.setInvitation(invitation);
        notificationRepository.save(n);
    }
}
