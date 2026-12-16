package com.knowgauge.core.service.review;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import com.knowgauge.core.model.QuestionSource;
import com.knowgauge.core.model.TestQuestionVersion;

/** Names the passages behind questions by document and page: their ids mean nothing to a reviewer (KG-96). */
public interface QuestionSourceService {

	/**
	 * The sources of each version, by version id: first the passages the question cites, then others that a verifier's
	 * reason names ("Source 411 states ..."), which may come from another question of the batch. A cited passage that no
	 * longer exists is {@link QuestionSource#unknown}.
	 */
	Map<Long, List<QuestionSource>> sourcesOf(Collection<TestQuestionVersion> versions);
}
