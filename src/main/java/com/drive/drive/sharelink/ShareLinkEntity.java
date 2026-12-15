package com.drive.drive.sharelink;

import com.drive.drive.common.entity.BaseEntity;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.permission.AccessRole;
import com.drive.drive.user.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "share_link")
@Getter
@Setter
@NoArgsConstructor
public class ShareLinkEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id")
    private ItemEntity item;

    @Column(nullable = false)
    private String tokenHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccessRole role =  AccessRole.VIEWER;


    private String passwordHash;

    private Instant expiresAt;


    private Instant revokedAt;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;




}
