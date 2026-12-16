package com.knowgauge.contract.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Where a passage behind a question comes from")
public record QuestionSourceDto(
		@Schema(description = "The passage (chunk), as in sourceChunkIds and in a verifier's reason (\"Source 411\")", example = "411") Long chunkId,
		@Schema(description = "The document; null, like the values below, when it was deleted", example = "12") Long documentId,
		@Schema(description = "The document's title, else its file name") String documentTitle,
		@Schema(description = "First page of the passage, from 1", example = "3") Integer startPage,
		@Schema(description = "Last page of the passage", example = "4") Integer endPage) {
}
