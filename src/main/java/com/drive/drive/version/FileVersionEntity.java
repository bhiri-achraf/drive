package com.drive.drive.version;

import com.drive.drive.common.entity.BaseEntity;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.user.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;


@Entity
@Table(name = "file_version")
@Getter
@Setter
@NoArgsConstructor
@Immutable
public class FileVersionEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "stored_object_id")
    private StoredObjectEntity storedObject;

    @Column(nullable = false)
    private int versionNumber;


    private String changeNote;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "created_by")
    private UserEntity createdBy;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "item_id")
    private ItemEntity item;



}
