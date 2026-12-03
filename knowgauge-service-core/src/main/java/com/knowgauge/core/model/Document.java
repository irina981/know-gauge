package com.knowgauge.core.model;

import java.time.Instant;

import com.knowgauge.core.model.enums.DocumentStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Document extends AuditableObject {
	private Long tenantId;

	private String title;

	private String originalFileName;

	private String contentType;

	private Long fileSizeBytes;

	private String storageKey;

	private Long topicId;

	private Integer version;

	private String etag;

	private DocumentStatus status;

	private String errorMessage;

	/** When the current or last ingestion was claimed (ADR020). */
	private Instant ingestionStartedAt;

	private Instant ingestedAt;
	
	 private String checksum;

}
