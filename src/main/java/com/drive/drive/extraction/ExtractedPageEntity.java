package com.drive.drive.extraction;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;

@Entity
@Table(name = "extracted_page")
@Getter
@Setter
@Immutable
@NoArgsConstructor
public class ExtractedPageEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name="extraction_job_id")
    private ExtractionJobEntity extractionJob;


    @Column(nullable = false)
    private int pageNumber;

    @Column(nullable = false)
    private String content;

    private BigDecimal confidence;
}
