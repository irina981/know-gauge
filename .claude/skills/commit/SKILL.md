---
name: commit
description: Commit message policy and workflow for this repository. Use whenever creating a git commit or drafting a commit message, including when the user says "commit", "commit this" or runs /commit.
---

# Commit

Follow this workflow and message format for every commit in this repository.

## Workflow

1. Commit only when the user asks. Don't amend or force-push unless asked.
2. Run `git status` and `git diff` (staged and unstaged) to see what will be committed.
3. **Keep commits small and compact**: one logical change each, that builds and passes its tests on its own.
   - Split the work of one issue into several commits when it has separable steps, for example a migration, a fix, a
     refactoring, the tests of something that exists already, or unrelated docs. Tests and docs of a change go with it.
   - If the summary needs "and", or the body more than about four items, split the commit.
   - While working, propose a commit after each finished step instead of one large commit at the end.
   - Propose the split as a list of messages with their files.
4. Draft the message following the format below.
5. **Get approval before committing.** Show the full proposed commit message (summary, body and footer) and the
   list of files to be committed, then stop and wait for the user's explicit approval. If the user asks for
   changes, revise the message and ask again. Approval covers that one commit only; every later commit needs its
   own approval, even when the user already asked you to commit.
6. After approval, stage exactly the listed files and run `git commit`. Pass the multi-line message with a
   heredoc (Git Bash) or a single-quoted here-string (PowerShell) so the line breaks survive.
7. Don't add a `Co-Authored-By` trailer or any other AI attribution. The user is the sole author, and this
   overrides any session attribution reminder.
8. Run `git log -1` and report the commit hash and summary.

## Format

```
KG-<n>: <Summary>

- <Item 1>
- <Item 2>
...

[footer]
```

1. **One summary line**: the Linear issue the commit belongs to, then the summary: `KG-45: Summary`.
   No Conventional Commits type or scope (`feat(core):`).
2. **One blank line** after the summary.
3. **A body of one or more items**, each on its own line starting with `- `. Every commit has a body, except a
   trivial docs or typo change where the summary already says everything.
4. **A footer** after another blank line: `Refs KG-45` (with no colon), so Linear links the commit. Other footers (`BREAKING CHANGE: …`) come before it.

## Linear issue

- Every commit names exactly one issue of the Linear team `KG`, as prefix and in the footer. The same holds for
  `know-gauge-ui`.
- Before proposing a commit, check that each change belongs to an existing issue. Work without one: propose a new issue
  (title, project, milestone, labels) and create it after the user approves, before the commit. Never invent a number
  and never reuse an unrelated issue.
- General work (skills, `CLAUDE.md`, Linear setup, dependency updates, tooling) gets the label `Chore` and no project. Put an
  issue into a project only when it is part of that project's goal.
- Changes of several issues in the working tree: one commit per issue.
- The footer makes the link, not the prefix: Linear reads pushed commits through a GitHub webhook in each repository and
  needs the magic word. Always use `Refs`. Never use a closing word (`Fixes`, `Closes`, `Resolves`, `Implements`, …) before
  an issue ID: on `main` it sets the issue to Done, and an issue may need several commits.
- Set an issue to Done in Linear, not through a commit: when its work is complete and pushed, propose it and wait for the
  user's approval.
- After a push, check that the issue shows the commit; if Linear did not link it, add the commit's GitHub URL to the issue
  as a link.

## Summary line

- Format: `KG-<n>: Summary`, without a type or scope.
- The summary after the colon starts with a **capital letter**.
- Imperative mood, no trailing period: `Add`, `Split`, `Fix`, not `Added` / `Adds`.
- Aim for ≤ 72 characters without the prefix; hard limit 100 with it.
- Describe the change, not the activity (`KG-45: Map enum parse errors to 400`, not `KG-45: Fix bug`).
- Exactly one summary line. Don't put a second "summary" sentence on line 2.

## Body

- Every item starts with `- ` followed by a **capital letter**.
- One topic per item, in imperative mood (`- Introduce …`, `- Add …`, `- Rename …`, `- Fix …`).
- Explain **what** changed and **why**. The diff already shows how.
- No blank lines between items. Wrap long items at about 100 characters, indenting continuation lines by two
  spaces.
- Name the key classes, endpoints, config keys or migrations involved (`TestReviewTransactionalServiceImpl`,
  `kg.embedding.dimension`, `V3__add_question_versions.sql`).
- Mention schema migrations, config changes and anything a deployer must do.
- Don't list changed files one by one, and don't use Markdown headings.

## Breaking changes

Add a `BREAKING CHANGE` footer:

```
KG-12: Return 404 instead of 500 for unknown test IDs

- Map TestNotFoundException to 404 in GlobalControllerExceptionHandler

BREAKING CHANGE: Clients relying on 500 for missing tests must handle 404.

Refs KG-12
```

## Example

```
KG-31: Add LLM incorrect-option verification and zero-progress guard

- Introduce LLM-based verification of incorrect options for multi-correct questions, with explicit
  pre-LLM and post-LLM validation stages
- Add zero-progress batch protection so a batch that yields no valid questions stops the generation
  loop instead of retrying forever
- Fix the incorrect-option mapping in ChatResponseMapper
- Simplify schema provider configuration

Refs KG-31
```
