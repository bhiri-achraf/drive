package com.drive.drive.user;

import com.drive.drive.common.entity.BaseUpdatedAtEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "users")
@Setter
@Getter
@NoArgsConstructor
public class UserEntity extends BaseUpdatedAtEntity {

    @Column(nullable = false,unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role =  UserRole.USER;

    @Column(nullable = false)
    private boolean active = true;

    private Instant emailVerifiedAt;

    @Column(nullable = false)
    private  long storageQuotaBytes = 5368709120L;

    // changed by UserRepository.addUsedBytes, in one atomic SQL update
    @Column(nullable = false)
    private  long storageUsedBytes = 0L;

}
