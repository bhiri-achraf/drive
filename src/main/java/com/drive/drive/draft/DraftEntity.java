package com.drive.drive.draft;

import com.drive.drive.common.entity.BaseUpdatedAtEntity;
import com.drive.drive.item.ItemEntity;
import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.user.UserEntity;
import com.drive.drive.version.FileVersionEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name ="draft" )
@Getter
@Setter
@NoArgsConstructor
public class DraftEntity extends BaseUpdatedAtEntity {
    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "item_id")
    private ItemEntity item;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "started_by")
    private UserEntity startedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "base_version_id")
    private FileVersionEntity baseVersion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stored_object_id")
    private StoredObjectEntity storedObject;

    private String content;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_version_id")
    private FileVersionEntity publishedVersion;

    @Version
    private int lockVersion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DraftStatus status =  DraftStatus.OPEN;

}
