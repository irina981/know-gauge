package com.knowgauge.infra.repository.jpa.entity;

import java.time.Instant;

import com.knowgauge.core.model.enums.DocumentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "documents")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@Getter
@Setter
public class DocumentEntity extends AuditableEntity {
	@Column(name = "tenant_id", nullable = false)
    private Long tenantId;
	
    @Column(nullable = false)
    private String title;

    @Column(name = "original_file_name", nullable = false)
    private String originalFileName;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Column(name = "version", nullable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus status;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    
    /** When the current or last ingestion was claimed (ADR020). */
    @Column(name = "ingestion_started_at")
    private Instant ingestionStartedAt;

    @Column(name = "ingested_at", nullable = false)
    protected Instant ingestedAt;
    
    @Column(name = "checksum", nullable = false)
    private String checksum;
}
