package com.drive.drive.extraction;

import com.drive.drive.common.entity.BaseEntity;
import com.drive.drive.storage.StoredObjectEntity;
import com.drive.drive.user.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "extraction_job")
@Getter
@Setter
@NoArgsConstructor
public class ExtractionJobEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stored_object_id")
    private StoredObjectEntity storedObject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by")
    private UserEntity requestedBy;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExtractionEngine engine = ExtractionEngine.PDFBOX;

    private String language;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExtractionStatus status = ExtractionStatus.PENDING;

    @Column(nullable = false)
    private int attempts;

    private Integer pageCount;

    private String errorMessage;

    private Instant startedAt;
    private Instant finishedAt;
}
