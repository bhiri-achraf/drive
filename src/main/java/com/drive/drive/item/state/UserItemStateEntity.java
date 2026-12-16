package com.drive.drive.item.state;

import com.drive.drive.item.ItemEntity;
import com.drive.drive.user.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "user_item_state")
@Getter
@Setter
@NoArgsConstructor
public class UserItemStateEntity {

    @EmbeddedId
    private UserItemStateId id;

    @MapsId("userId")
    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @MapsId("itemId")
    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "item_id")
    private ItemEntity item;

    private Instant starredAt;

    private Instant lastOpenedAt;


}
