package com.knowgauge.core.port.embedding;

import java.util.List;

public interface EmbeddingService {

	/**
	 * @param tokens what the provider counted for the call; 0 when it did not say
	 */
	record Embedded(List<float[]> vectors, int tokens) {

		/** The vector of a single text. */
		public float[] vector() {
			return vectors.get(0);
		}
	}

	Embedded embed(String text);

	Embedded embed(List<String> texts);

	String modelName();

}
