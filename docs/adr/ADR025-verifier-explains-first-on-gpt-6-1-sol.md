# ADR025 - The Verifier Explains First and Runs on gpt-6.1-sol
* Date: Dec 27, 2026
* Status: [ACCEPTED]
* Author: Irina Mijatovic (drafted with Claude Code)

## Decision

- **Explanation before verdict.** In `verification-output-template.json`, `explanation` comes before `verdict` and
  `replacementAnswer`. `OpenAiClientImpl` builds the reply schema in this order, so the model writes its reasoning
  before it decides.
- **`gpt-6.1-sol` replaces `gpt-4.1`** as the default verification model (`kg.testgen.verification.chat-model.openai.model`,
  `KG_VERIFICATION_MODEL` in `prod`). `gpt-6` is added to the prefixes for structured output and for reasoning models.
- The prompt text (`incorrect-options-verification.txt`) stays as it is.
- The review page shows the whole explanation, also when it contradicts the flag. The app does not ignore such a flag.

This replaces the field order of [ADR006](ADR006-restore-original-verification-prompt.md) and the model of
[ADR003](ADR003-grounded-reason-first-verification.md).

## Context

For "How long may an electric car charger be booked for in PeoplePortal?" (source: up to 3 hours), `gpt-4.1` flagged the
distractor "Up to 4 hours" with `verdict: true` and the explanation "Therefore, 'Up to 4 hours' is incorrect, … No
answers are TRUE for this question". The verdict was already written when the model reasoned.

Trial with the same inputs in both field orders (temperature 0 for `gpt-4.1`, reasoning effort `low` for `gpt-6.1-sol`).
"Planted" is a batch of four questions, each with one distractor that is really correct (Foam from ADR003 among them).
"Traps" is a batch of five questions whose distractors are all wrong for the question as asked, for example advantages
offered as a disadvantage (ADR006) and a question with "NOT true". "Real calls" are six recorded batches of
generated questions.

| Model | Field order | Planted answers found | Wrong flags, traps | Wrong flags, real calls |
|---|---|---|---|---|
| `gpt-4.1` | verdict first | 5 of 20 | 15 in 5 runs | 0 in 30 runs |
| `gpt-4.1` | explanation first | 8 of 20 | 15 in 5 runs | 0 in 30 runs |
| `gpt-6.1-sol` | verdict first | 16 of 16 | 0 in 4 runs | 0 in 24 runs |
| `gpt-6.1-sol` | explanation first | 16 of 16 | 0 in 4 runs | 0 in 24 runs |

- All wrong flags of `gpt-4.1` were on the "NOT true" question.
- The flag on the car charger question did not come back in 25 runs of `gpt-4.1` with the old order, so the trial cannot
  show that the new order prevents it. It is a rare, random mistake.
- The trial is small, and the planted questions and traps were written by hand.

## Options Considered

### Option 1 (SELECTED): Explanation first, on gpt-6.1-sol

#### Consequences
* Adopted because: it found every planted answer and gave no wrong flag.
* Adopted because: a verdict written after the reasoning can follow it. An answer judged false in the end is ignored by
  `VerificationResponseMapper`, which flags only true verdicts.
* Adopted despite: the field order made no difference for `gpt-6.1-sol` in the trial.
* Adopted despite: hidden reasoning tokens are paid as output. In the trial a batch used about 10 to 370 output tokens.
  The list price per million tokens is 2 / 10 USD instead of 2 / 8 USD.

### Option 2: Only change the field order, keep gpt-4.1

#### Consequences
* Rejected because: it still missed more than half of the planted answers and flagged correct distractors of the
  "NOT true" question.

### Option 3: Ignore a flag whose explanation contradicts it

#### Consequences
* Rejected because: recognising a contradiction by its words is unreliable and could hide a real problem. The reviewer
  sees the whole explanation and keeps the question as it is.

## Advice
* An admin who set another "Answer checking model" on the System settings page keeps it: the setting overrides the
  properties.
* Add a token price for `gpt-6.1-sol` on the System settings page, otherwise the usage page has no cost for it.

## Supporting Material
* [ADR003 - Grounded, reason-first distractor verification](ADR003-grounded-reason-first-verification.md)
* [ADR006 - Restore the original verification prompt](ADR006-restore-original-verification-prompt.md)
* [Test generation](../architecture/06-test-generation.md)
