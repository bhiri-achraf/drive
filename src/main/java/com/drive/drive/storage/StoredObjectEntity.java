package com.drive.drive.storage;

import com.drive.drive.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "stored_object")
@Getter
@Setter
@NoArgsConstructor
@Immutable
public class StoredObjectEntity extends BaseEntity {

    @Column(nullable = false,unique = true)
    private String storageKey;


    @Column(nullable = false,unique = true)
    private String checksumSha256;

    @Column(nullable = false)
    private String mimeType;

    @Column(nullable = false)
    private long sizeBytes;



}
