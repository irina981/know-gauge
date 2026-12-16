package com.knowgauge.core.model;

/**
 * Where a passage (chunk) that a question or its verifier cites comes from, as people know it (KG-96).
 *
 * @param documentId    {@code null} when the document was deleted, or its passage may not be read; the other values are
 *                      {@code null} then too
 * @param documentTitle the title, else the file name
 * @param startPage     first page of the passage, from 1
 */
public record QuestionSource(Long chunkId, Long documentId, String documentTitle, Integer startPage,
		Integer endPage) {

	public static QuestionSource unknown(Long chunkId) {
		return new QuestionSource(chunkId, null, null, null, null);
	}
}
