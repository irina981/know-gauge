# Demo content

Sources for the sample documents that the `local` profile uploads at startup (`DevDocumentSeeder`).

| Folder | Topic (`R__dev_seed_topics.sql`) | Content |
|---|---|---|
| `employee-onboarding/` | Corvane Systems › Employee Onboarding & Compliance (7000) | 15 workplace policies for **Corvane Systems**, a fictional software company |
| `office-guides/` | Corvane Systems › Office Guides (9000) | 3 office guides with the same 4 subjects each, written for **focused** tests |
| `english-lessons/` | *Nina's personal workspace* (`R__dev_workspaces.sql`, topic 8) | 1 English lesson about work; not in the shared library |
| `brightline/` | *Organization Brightline Logistics* (`R__dev_workspaces.sql`, topics 2–4) | 3 procedures for **Brightline Logistics**, a fictional logistics company: the seeded organization workspace, not the shared library |
| `java-guide/` | Core Java (2500) | 12 long chapters (20 pages or more each) about Java 21, one per area; see "Core Java" below |
| `english-course/` | English Grammar and Usage (12500) | 13 long chapters from VOA Learning English, one per area; see "English Grammar and Usage" below |
| `ai-course/` | Generative and Responsible AI (11500) | 14 long chapters from UK government guidance and Microsoft's course, one per area; see "Generative and Responsible AI" below |
| `algorithms/` | *Not seeded for now* (was Programming › Algorithms for Coding Interviews, 5000) | 4 documents of interview algorithm patterns; every pattern has idea, when to use it, complexity, sample tasks. Sources only; see `TODO.md` 3.1 |
| – | *Petra's and Nina's personal workspaces* (topics 5–7) | 3 tutorials about modern Java, prompting and system design, provided as PDFs only; not in the shared library |

Both Corvane sets sit under the root topic **Corvane Systems (demo company)** (6000).

All text is original and written for KnowGauge, unless its section below names another source. Corvane Systems, its products, tools (TripDesk, ExpenseHub,
PeoplePortal, Corvane Vault and so on) and contacts are fictional. Email addresses use the reserved `.example` domain.
Each PDF ends with a disclaimer saying so.

Front matter can set `brand` (the line above the title, default Corvane Systems), `lang` (`en` or `sr`, for the
header labels) and `disclaimer`.

## Writing guidelines

The documents are designed to produce good multiple-choice questions:

- Keep each document short (about 3 pages), so ingestion and test generation stay fast and cheap. The long guides
  (Core Java, English Grammar and Usage, Generative and Responsible AI) are the exception: they need enough text for many tests on the same area.
- Prefer concrete, checkable facts: thresholds, deadlines, roles, numbered steps, do/don't lists and short examples.
- Use values that are easy to confuse (1 hour vs 24 hours vs 72 hours, €50 vs €100 vs €150). They give the
  verifier realistic distractors to check.
- Keep shared facts consistent across documents: contacts (Security Desk ext. 4444, IT Service Desk ext. 2222,
  internal emergency ext. 3333), offices (Rotterdam, Lisbon, Kraków) and tool names.

## Format

Each file starts with front matter. `pdf` is the output file name in `resources/devdocs/`, and the other fields fill
the document header:

```
---
title: Code of Conduct
pdf: Corvane - Code of Conduct.pdf
docid: ETH-001
version: 4.0
effective: 1 January 2026
owner: Ethics & Compliance Office
appliesTo: All employees
---
```

The body supports a small Markdown subset: `#`–`###` headings, paragraphs, `-` and `1.` lists, tables, `>` quotes,
`**bold**`, `*italic*`, `` `code` `` and fenced code blocks. A block marked `output` is shown as the output of the example
before it.

### Checked Java examples

Every fenced `java` block is a complete example that `CheckExamples.java` compiles as Java 21 and runs. The words after
`java` say what must happen:

| Block | Expected |
|---|---|
| ```` ```java ```` | Compiles and runs. An `output` block right after it must match exactly |
| ```` ```java error ```` | Does not compile |
| ```` ```java throws ```` | Compiles and ends with an exception |
| ```` ```java compile ```` | Compiles, is not run |

```bash
java demo-content/CheckExamples.java demo-content/java-guide
```

## Building the PDFs

The PDFs are committed, so you only need this after editing a source. It needs Node.js and Microsoft Edge or Google
Chrome (set `KG_PDF_BROWSER` or pass `--browser <path>` if neither is found in the default location):

```bash
node demo-content/build-pdfs.mjs
```

Add `--set <folder>` to build only one folder, for example `--set office-guides`, and `--file <name.md>` for only one
file of it. The other PDFs are then left unchanged. `--out <dir>` writes the PDFs to another folder, to look at them first.

To add a document, create the Markdown file, build the PDFs and add a `SeedDocument` entry in `DevDocumentSeeder`.
Never change the `originalFileName` of a document that is already seeded: it is the seeder's idempotency key.

## Office Guides: material for focused tests

`FOCUSED` coverage takes only the passages close to a focus text instead of a balanced sample. The three office
guides (Rotterdam, Lisbon, Kraków) all have the same four sections, and the subjects are deliberately far apart, so it
is easy to see whether a question belongs to the focus. Generate from the **Office Guides** topic with a focus such
as:

| Focus text | Every question should be about |
|---|---|
| Fire evacuation, alarms, assembly points and fire wardens | Section 1 of each guide: stairwells, assembly points, warden vests, drills |
| Parking, electric car charging, bicycles and public transport | Section 2: parking spaces and booking, chargers, bike storage, travel allowances |
| Kitchen, coffee, fridge rules and team lunches | Section 3: free drinks, fridge clean-out days, dishwasher, lunches |
| Booking meeting rooms and registering visitors | Section 4: room check-in, booking limits, video-wall rooms, visitor badges |

Each focus selects 6 to 9 passages from all three guides. A focused test can ask up to two questions per passage,
so ask for **5 to 12 questions**: a focus with too few close passages fails with a clear message (including how many
questions would fit) instead of padding the test with unrelated material. Compare with a balanced test over the same
topic, whose questions mix all four subjects.

## Core Java

Core Java (2500) is a guide to Java 21, written for KnowGauge: twelve chapters
with 282 pages, one per area, with checked examples (see "Checked Java examples"). It has enough text for many
tests about the same area, and for learning paths with several areas.

| Sub-topic | Chapters |
|---|---|
| Java Language (2510) | 01 Data Types and Operators, 02 Strings and Text, 03 Classes and Inheritance, 04 Interfaces, Enums and Records, 05 Exceptions |
| Collections and Functional Java (2520) | 06 Generics, 07 Collections, 08 Lambdas and Streams |
| Concurrency and the JVM (2530) | 09 Concurrency, 10 JVM and Memory |
| Standard Library (2540) | 11 Date and Time, 12 Files and IO |

The focus suggestions of the topic follow the chapters, one each. Each one selects 23 to 40 chunks, mostly from its
chapter (checked with the embedding model).

## English Grammar and Usage

English Grammar and Usage (12500) has thirteen chapters with 368 pages, one per area. The
text comes from the *Everyday Grammar* and *Ask a Teacher* articles of
[VOA Learning English](https://learningenglish.voanews.com) (Voice of America). VOA's own texts are in the public domain, also
for commercial use, and VOA asks to be named
([terms](https://learningenglish.voanews.com/p/6861.html)). Every chapter names VOA and lists its articles at the end. Song
lyrics, film quotes, texts of news agencies, exercises and references to the audio programmes were left out, because they
are not VOA's or make no sense in a document.

| Sub-topic | Chapters |
|---|---|
| Verbs (12510) | 01 Tenses, 02 Modal Verbs, 03 Conditionals and Wishes, 04 Passive and Reported Speech, 05 Gerunds and Infinitives, 06 Phrasal Verbs |
| Words and Phrases (12520) | 07 Nouns, Articles and Quantifiers, 08 Pronouns and Agreement, 09 Adjectives and Adverbs, 10 Prepositions |
| Sentences and Usage (12530) | 11 Clauses and Questions, 12 Confused Words, 13 Everyday Conversation |

The focus suggestions of the topic follow the chapters, one each. Each one selects 26 to 40 chunks (checked
with the embedding model), most of them mainly from their chapter. The ones on clauses and on confused words also find many
chunks of other chapters.

## Generative and Responsible AI

Generative and Responsible AI (11500) has fourteen chapters with 266 pages, one per area. The text is
selected and shortened from official sources that allow reuse, also commercially, when they are named. Every chapter names its
license and lists its sources at the end:

| Source | License |
|---|---|
| UK government: [AI Playbook](https://www.gov.uk/government/publications/ai-playbook-for-the-uk-government), [AI Insights](https://www.gov.uk/government/publications/ai-insights), [Data and AI Ethics Framework](https://www.gov.uk/government/publications/data-ethics-framework), [Introduction to AI assurance](https://www.gov.uk/government/publications/introduction-to-ai-assurance), [Guidelines for AI procurement](https://www.gov.uk/government/publications/guidelines-for-ai-procurement) and [guidance to civil servants](https://www.gov.uk/government/publications/guidance-to-civil-servants-on-use-of-generative-ai) | [Open Government Licence v3.0](https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/), © Crown copyright |
| Microsoft: [Generative AI for Beginners](https://github.com/microsoft/generative-ai-for-beginners) | [MIT](https://github.com/microsoft/generative-ai-for-beginners/blob/main/LICENSE), Copyright (c) Microsoft Corporation |

Setup steps, exercises, long code and images of the originals were left out.

| Sub-topic | Chapters |
|---|---|
| How AI Works (11510) | 01 AI Foundations, 02 Generative AI and LLMs, 03 Models and Fine-Tuning |
| Building with AI (11520) | 04 Prompt Engineering, 05 Search and RAG, 06 AI Agents, 07 Building AI Applications, 13 AI Projects, 14 AI Case Studies |
| Responsible AI (11530) | 08 AI Security, 09 AI Ethics, 10 Fairness and Society, 11 Privacy and Law, 12 Governance and Assurance |

The focus suggestions of the topic follow the chapters, one each. Each one selects 23 to 40 chunks (checked
with the embedding model). The chapters share themes, so the broad ones, e.g. on the fields of AI, find more chunks of other
chapters than of their own.
