package com.drive.drive.common.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@MappedSuperclass
@Getter
@NoArgsConstructor
public abstract class BaseUpdatedAtEntity extends BaseEntity {


    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}
