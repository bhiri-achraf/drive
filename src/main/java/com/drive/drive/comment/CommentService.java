package com.drive.drive.comment;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.activity.ActivityService;
import com.drive.drive.activity.ActivityType;
import com.drive.drive.common.exception.BadRequestException;
import com.drive.drive.common.exception.ForbiddenException;
import com.drive.drive.common.exception.NotFoundException;
import com.drive.drive.common.web.PageResponse;
import com.drive.drive.common.web.Paging;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.permission.Access;
import com.drive.drive.permission.AccessService;
import com.drive.drive.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Threads of one level: a comment, and replies under it (a reply to a reply joins the same thread).
 * Viewers read, commenters write, the author edits, the author or the owner deletes, anyone who can comment resolves.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final AccessService accessService;
    private final ActivityService activityService;

    public PageResponse<CommentResponse> list(Long userId, Long itemId, int page, int size) {
        accessService.require(userId, itemId, Access.VIEWER);
        return PageResponse.from(commentRepository
                .findByItemId(itemId, Paging.of(page, size, null, Map.of(), Sort.by("createdAt")))
                .map(CommentResponse::from));
    }

    @Transactional
    public CommentResponse add(Long userId, Long itemId, CommentRequest request) {
        ItemEntity item = accessService.require(userId, itemId, Access.COMMENTER);

        CommentEntity parent = null;
        if (request.parentId() != null) {
            parent = commentRepository.findById(request.parentId())
                    .filter(c -> c.getItem().getId().equals(itemId)) // a reply stays on the same file
                    .orElseThrow(() -> new NotFoundException("Comment not found"));
            if (parent.getParent() != null) {
                parent = parent.getParent(); // reply to a reply = reply in the same thread
            }
        }

        CommentEntity comment = new CommentEntity();
        comment.setItem(item);
        comment.setParent(parent);
        comment.setAuthor(userRepository.getReferenceById(userId));
        comment.setBody(request.body().trim());
        commentRepository.save(comment);

        // tell the owner, and the person who started the thread
        ActivityEventEntity event = activityService.record(userId, item, ActivityType.COMMENT_ADDED,
                Map.of("commentId", comment.getId()));
        List<Long> recipients = new ArrayList<>(List.of(item.getOwner().getId()));
        if (parent != null) {
            recipients.add(parent.getAuthor().getId());
        }
        activityService.notify(event, recipients);
        return CommentResponse.from(comment);
    }

    @Transactional
    public CommentResponse edit(Long userId, Long commentId, EditCommentRequest request) {
        CommentEntity comment = visibleComment(userId, commentId);
        if (!comment.getAuthor().getId().equals(userId)) {
            throw new ForbiddenException("Only the author can edit a comment");
        }
        comment.setBody(request.body().trim());
        commentRepository.flush();
        return CommentResponse.from(comment);
    }

    @Transactional
    public void delete(Long userId, Long commentId) {
        CommentEntity comment = visibleComment(userId, commentId);
        boolean author = comment.getAuthor().getId().equals(userId);
        boolean owner = comment.getItem().getOwner().getId().equals(userId);
        if (!author && !owner) {
            throw new ForbiddenException("Only the author or the owner can delete a comment");
        }
        commentRepository.delete(comment); // its replies go with it (ON DELETE CASCADE)
    }

    @Transactional
    public CommentResponse resolve(Long userId, Long commentId, boolean resolved) {
        CommentEntity comment = visibleComment(userId, commentId);
        accessService.require(userId, comment.getItem(), Access.COMMENTER);
        if (comment.getParent() != null) {
            throw new BadRequestException("Only a thread (the first comment) can be resolved");
        }
        if (resolved && comment.getResolvedAt() == null) {
            comment.setResolvedAt(Instant.now());
            comment.setResolvedBy(userRepository.getReferenceById(userId));
            ActivityEventEntity event = activityService.record(userId, comment.getItem(),
                    ActivityType.COMMENT_RESOLVED, Map.of("commentId", commentId));
            activityService.notify(event, List.of(comment.getAuthor().getId()));
        } else if (!resolved) {
            comment.setResolvedAt(null);
            comment.setResolvedBy(null);
        }
        commentRepository.flush();
        return CommentResponse.from(comment);
    }

    // the comment exists and I can still see its file
    private CommentEntity visibleComment(Long userId, Long commentId) {
        CommentEntity comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new NotFoundException("Comment not found"));
        if (accessService.accessOf(userId, comment.getItem()) == Access.NONE) {
            throw new NotFoundException("Comment not found");
        }
        return comment;
    }
}
