package com.drive.drive.notification;

import com.drive.drive.activity.ActivityEventEntity;
import com.drive.drive.common.entity.BaseEntity;
import com.drive.drive.invitation.InvitationEntity;
import com.drive.drive.user.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "notification")
@Getter
@Setter
@NoArgsConstructor
public class NotificationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "recipient_id")
    private UserEntity recipient;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "activity_event_id")
    private ActivityEventEntity activityEvent;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invitation_id")
    private InvitationEntity invitation;

    private Instant readAt;

}
