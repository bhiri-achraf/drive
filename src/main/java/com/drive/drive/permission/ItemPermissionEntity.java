package com.drive.drive.permission;

import com.drive.drive.common.entity.BaseUpdatedAtEntity;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.user.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "item_permission")
@Getter
@Setter
@NoArgsConstructor
public class ItemPermissionEntity extends BaseUpdatedAtEntity {

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "item_id")
    private ItemEntity item;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "user_id")
    private UserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccessRole role;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "granted_by")
    private UserEntity grantedBy;

    private Instant expiresAt;




}
