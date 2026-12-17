package com.knowgauge.core.service.testgeneration.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.knowgauge.core.model.enums.OptionLetter;

class OptionLetterReferencesTest {

	/** A → C, B → D, C → A, D → B. */
	private static final Map<OptionLetter, OptionLetter> NEW_LETTERS = Map.of(OptionLetter.A, OptionLetter.C,
			OptionLetter.B, OptionLetter.D, OptionLetter.C, OptionLetter.A, OptionLetter.D, OptionLetter.B);

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '~', value = {
			"Option B is also correct, so the question has more than one valid answer. | Option D is also correct, so the question has more than one valid answer.",
			"Options B and C are also explicitly required. | Options D and A are also explicitly required.",
			"Options A, B, and D are wrong. | Options C, D, and B are wrong.",
			"Option B is also correct, so only marking A creates the intended broken test. | Option D is also correct, so only marking C creates the intended broken test.",
			"It is the administrative center of Vojvodina, so B is additionally correct. | It is the administrative center of Vojvodina, so D is additionally correct.",
			"B and C are also correct. | D and A are also correct.",
			"So B and A are also correct; B is the selected answer. | So D and C are also correct; D is the selected answer.",
			"A power socket is also required, making C another correct option; A is the selected answer. | A power socket is also required, making A another correct option; C is the selected answer.",
			"The correct answer is B. | The correct answer is D.",
			"The correct answer is B because the policy says so. | The correct answer is D because the policy says so.",
			"Answer (B) and option 'C' match the policy. | Answer (D) and option 'A' match the policy." })
	void referencesFollowTheirOption(String text, String expected) {
		assertThat(OptionLetterReferences.remap(text, NEW_LETTERS)).isEqualTo(expected);
	}

	@ParameterizedTest
	@ValueSource(strings = { "A personal device must have a screen lock.", "Vitamin C is correct for this deficiency.",
			"C is a compiled language.", "C is a popular choice for drivers.", "Making C programs safe is hard.", "The answer is A personal device with a PIN.",
			"The options C++ and B-tree are unrelated.", "Options A-C are wrong.", "Options A to C are wrong.",
			"Plan B is used when the VPN fails.", "It is the second answer in section D of the policy." })
	void otherTextStays(String text) {
		assertThat(OptionLetterReferences.remap(text, NEW_LETTERS)).isEqualTo(text);
	}

	@Test
	void missingExplanationStaysMissing() {
		assertThat(OptionLetterReferences.remap(null, NEW_LETTERS)).isNull();
	}
}
