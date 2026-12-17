package com.knowgauge.core.service.testgeneration.validation;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.knowgauge.core.model.enums.OptionLetter;

/**
 * Finds the option letters that a text refers to ("Option B", "Options B and C", "B is also correct"), to follow
 * them to their new place after a shuffle.
 *
 * <p>
 * Only clear English references count. A letter that may mean something else ("Vitamin C is ...", "A personal device")
 * stays, as a wrong letter is better than a changed fact.
 */
final class OptionLetterReferences {

	/** One letter: not part of a longer name (C++, B-tree, A4), nor the start of a range (A-C, A to C). */
	private static final String LETTER = "['\"(]?\\b[A-D]\\b(?![+#&]|[-–]\\w|\\s+(?:to|through)\\s+[A-D]\\b)['\")]?";

	/** One or more letters: "B", "B and C", "A, B, or D". */
	private static final String LETTERS = LETTER + "(?:(?:\\s*,\\s*(?:and\\s+|or\\s+)?|\\s*[/&]\\s*|\\s+(?:and|or)\\s+)"
			+ LETTER + ")*";

	/** What only an option is said to be: "also correct", "another correct option", "the selected answer". */
	private static final String VERDICT = "(?:(?:\\w+ly|also|not|both|too|the|an?|another|only|one)\\s+){0,4}"
			+ "(?:correct|incorrect|right|wrong|true|false|valid|invalid|selected|marked|chosen|keyed|intended)\\b";

	private static final Pattern REFERENCE = Pattern.compile(
			// "Option B", "answers B and C"
			"\\b(?i:options?|answers?|choices?|statements?|distractors?)\\s+" + LETTERS
					// "the correct answer is B", but not "the answer is A personal device"
					+ "|\\b(?i:options?|answers?|choices?)(?:\\s+(?:is|are)|:)\\s+" + LETTERS
					+ "(?!\\s+(?!(?:because|since|as|and|or|not)\\b)\\p{L})"
					// "only marking A creates ..."
					+ "|\\b(?i:marking|selecting|choosing|picking)\\s+" + LETTERS
					// "so B is additionally correct", but not "Vitamin C is ..." or "C is a language"
					+ "|(?:^|[.,;:(]\\s*|\\b(?i:so|and|but|or|that|because|since|while|although|only|both|if|then)\\s+)"
					+ LETTERS + "(?=\\s+(?:is|are|was|were|would\\s+be)\\s+" + VERDICT + ")"
					// "making C another correct option"
					+ "|\\b(?i:making|makes|make|leaving|leaves)\\s+" + LETTERS + "(?=\\s+(?:as\\s+)?" + VERDICT + ")");

	private static final Pattern SINGLE_LETTER = Pattern.compile("\\b[A-D]\\b");

	private OptionLetterReferences() {
	}

	/** The text with every reference changed to the option's new letter. */
	static String remap(String text, Map<OptionLetter, OptionLetter> newLetters) {
		if (text == null) {
			return null;
		}
		return REFERENCE.matcher(text)
				.replaceAll(reference -> Matcher.quoteReplacement(SINGLE_LETTER.matcher(reference.group())
						.replaceAll(letter -> newLetters.get(OptionLetter.valueOf(letter.group())).name())));
	}
}
