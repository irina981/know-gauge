# Demo content

Sources for the sample documents that the `local` profile uploads at startup (`DevDocumentSeeder`).

| Folder | Topic (`R__dev_seed_topics.sql`) | Content |
|---|---|---|
| `employee-onboarding/` | Corvane Systems › Employee Onboarding & Compliance (7000) | 15 workplace policies for **Corvane Systems**, a fictional software company |
| `office-guides/` | Corvane Systems › Office Guides (9000) | 3 office guides with the same 4 subjects each, written for **focused** tests |
| `gradovi-srbije/` | Gradovi Srbije (10000) | 4 Serbian city guides (Latin script) with the same 4 sections each; real facts |
| `english-lessons/` | English Lessons (B1–B2) (12000) | 4 English lessons for intermediate learners with the same 4 sections each |
| `brightline/` | *Organization Brightline Logistics* (`R__dev_workspaces.sql`, topics 2–4) | 3 procedures for **Brightline Logistics**, a fictional logistics company: the seeded organization workspace, not the shared library |
| `java-guide/` | Programming › Java › Complete Java Guide (2500) | 12 long chapters (20 pages or more each) about Java 21, one per area; see "Complete Java Guide" below |
| `english-course/` | English Lessons (B1–B2) › Complete English Course (12500) | 13 long chapters from VOA Learning English, one per area; see "Complete English Course" below |
| `ai-course/` | AI in Day-to-Day Work › Complete AI Course (11500) | 14 long chapters from UK government guidance and Microsoft's course, one per area; see "Complete AI Course" below |
| `algorithms/` | *Not seeded for now* (was Programming › Algorithms for Coding Interviews, 5000) | 4 documents of interview algorithm patterns; every pattern has idea, when to use it, complexity, sample tasks. Sources only; see `TODO.md` 3.1 |
| – | AI in Day-to-Day Work (11000) | 9 tutorials in 3 sub-topics, provided as PDFs only (no source folder); see "AI in Day-to-Day Work" below |
| – | Programming › Java (2000) | 7 lessons provided as PDFs only (no source folder); see "Java" below |
| – | Programming › System Design (3000) | 5 lessons provided as PDFs only (no source folder); see "System Design" below |

Both Corvane sets sit under the root topic **Corvane Systems (demo company)** (6000).

All text is original and written for KnowGauge, unless its section below names another source. Corvane Systems, its products, tools (TripDesk, ExpenseHub,
PeoplePortal, Corvane Vault and so on) and contacts are fictional. Email addresses use the reserved `.example` domain.
Each PDF ends with a disclaimer saying so. The city guides are not about Corvane: they give general, real information,
and their disclaimer says to check official sources.

Front matter can set `brand` (the line above the title, default Corvane Systems), `lang` (`en` or `sr`, for the
header labels) and `disclaimer`.

## Writing guidelines

The documents are designed to produce good multiple-choice questions:

- Keep each document short (about 3 pages), so ingestion and test generation stay fast and cheap. The complete guides
  and courses are the exception: they need enough text for many tests on the same area.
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

## Gradovi Srbije

The city guides use the same four sections in every document, so a balanced test from the root topic covers all of
them, and a focused test on one section draws it from every document. Real-world subjects overlap more than the office
guides (landmarks are historic, festivals take place at landmarks), so some focus texts select more cleanly than
others. These were checked with the embedding model:

| Topic | Focus text | Selects |
|---|---|---|
| Gradovi Srbije | Hrana i piće, tradicionalna jela i rakija | Food sections of all four cities |
| Gradovi Srbije | Festivali i manifestacije: koncerti, film i pozorište | Festival sections of all four cities |
| Gradovi Srbije | Istorija grada: osnivanje, vladari, ratovi i oslobođenje | Mostly history, some landmarks |
| Gradovi Srbije | Znamenitosti za obilazak: tvrđave, spomenici, muzeji i parkovi | Mostly landmarks, some festivals |

Generate Serbian tests with **Language: Serbian**.

## AI in Day-to-Day Work

AI in Day-to-Day Work (11000) is a set of nine four-page tutorials provided as PDFs only, ordered from basics to
advanced practice and grouped into three sub-topics:

| Sub-topic | Documents |
|---|---|
| AI Foundations (11010) | 01 What AI Can and Cannot Do, 02 Prompting for Useful Results, 03 AI Tools and Workflow Selection |
| Everyday AI Workflows (11020) | 04 Writing, Email, and Meeting Notes, 05 Research, Learning, and Synthesis, 06 AI for Developer Productivity |
| Reliability and Governance (11030) | 07 Data Privacy and AI Safety, 08 Grounding and RAG in Workflows, 09 Automation, Evaluation, and Human Review |

Each document has four lessons with a worked example, an exercise and an assessment target. Balanced tests over one
sub-topic or the whole set show how evenly the questions spread across documents.

The documents share themes (verification, human review, evidence), so focus texts select less cleanly than in the
other sets. These were checked with the embedding model:

| Focus text | Selects |
|---|---|
| What AI can and cannot do: language models, tokens, hallucinations and verification | Mostly document 01 (17 passages) |
| Prompting: prompt components, few-shot examples and structured output | Document 02 (8 passages) |
| Choosing AI tools and designing supervised AI workflows | Documents 01, 03 and 09 (9 passages) |
| Meeting notes: decisions, action items, owners and status updates | Document 04 (6 passages) |
| Code generation, debugging, unit tests and code review | Mostly document 06 (9 passages) |
| Sensitive data, privacy and prompt injection | Mostly document 07, plus document 06's security lesson (13 passages) |
| RAG and grounding: retrieval, chunking and evaluating retrieved evidence | Document 08 (5 passages) |
| Evaluating AI quality: test datasets, metrics and monitoring | Documents 03 and 09 (9 passages) |

Research and synthesis (document 05) has no suggestion: every wording also selected the retrieval and evaluation
lessons, which use the same vocabulary.

## English Lessons (B1–B2)

Four lessons (travel, work, health, technology), each with vocabulary, one grammar point, common mistakes and useful
phrases. A focus on one grammar point selects exactly that lesson's grammar section; the section focuses select the
matching section from every lesson (checked with the embedding model):

| Focus text | Selects |
|---|---|
| Present perfect and past simple | The grammar section of Lesson 1 |
| The passive voice | The grammar section of Lesson 4 |
| Useful phrases for everyday situations | Useful phrases of all four lessons, plus some lesson introductions |
| Common mistakes and their corrections | Common mistakes of all four lessons, plus some lesson introductions |

Grammar focuses match only a few passages: ask for 3 to 5 questions.

## System Design

Programming › System Design (3000) is a five-lesson tutorial series provided as PDFs only (there is no Markdown
source here): System Design Fundamentals, Scalability and Performance, Data Storage and Consistency, Distributed
Systems and Messaging, and Reliability, Security, and Observability. Each lesson has four pages; all five are
documents directly in System Design, uploaded (and so listed) in lesson order.

Each focus text names a subject a whole test is realistically about, and selects enough passages for one
(checked with the embedding model):

| Focus text | Selects |
|---|---|
| Scalability and performance | Mostly Lesson 2, some of Lesson 1 (17 passages) |
| Caching and load balancing | Lesson 2 (11 passages) |
| Databases: storage, replication, sharding and consistency | Mostly Lesson 3 (17 passages) |
| Data consistency and transactions | Lessons 3 and 4 (15 passages) |
| Messaging and asynchronous communication between services | Lesson 4 (11 passages) |
| Reliability and fault tolerance | Mostly Lessons 5 and 4 (22 passages) |
| Security and observability of production systems | Mostly Lesson 5's security and observability pages (11 passages) |
| Capacity estimation and requirements | Lessons 1 and 2 (19 passages) |

The generate form offers these as suggestions (`DevFocusSuggestionsController`, dev profile only).

## Java

Programming › Java (2000) is a seven-lesson tutorial series provided as PDFs only, like System Design: Java Language
Fundamentals; Modern Java: Streams, Records, Optionals; JVM Memory and Garbage Collection; Processes, Threads, and
Java Concurrency; Spring Framework Fundamentals; Spring Boot Practical Guide; and Quarkus Fundamentals and
Architecture. Each lesson has four pages; all seven are documents directly in Java, in lesson order.

Each focus text names a subject a whole test is realistically about, and selects enough passages for one
(checked with the embedding model):

| Focus text | Selects |
|---|---|
| Threads, synchronization and concurrency in Java | Mostly the concurrency lesson (16 passages) |
| Memory management and garbage collection in the JVM | The JVM lesson (11 passages) |
| Classes, objects, inheritance and interfaces in Java | Mostly the fundamentals lesson (11 passages) |
| Lambdas, streams, records and Optional in modern Java | Mostly the modern Java lesson (20 passages) |
| Spring Framework and Spring Boot | The Spring and Spring Boot lessons (16 passages) |
| Dependency injection and beans in Spring | Spring and Spring Boot, plus Quarkus CDI (18 passages) |
| Transactions and database access | Spring, Spring Boot and Quarkus persistence pages (8 passages) |
| Web applications and REST endpoints | Spring MVC, Spring Boot and Quarkus REST (10 passages) |
| Monitoring, health checks and observability of Java services | JVM tooling, Actuator and Quarkus deployment (18 passages) |
| Quarkus and cloud-native Java | The Quarkus lesson (8 passages) |

The generate form offers these as suggestions (`DevFocusSuggestionsController`, dev profile only).

## Complete Java Guide

Programming › Java › Complete Java Guide (2500) is a complete guide to Java 21, written for KnowGauge: twelve chapters
with 282 pages, one per area, with checked examples (see "Checked Java examples"). It has enough text for many
tests about the same area, and for learning paths with several areas.

| Sub-topic | Chapters |
|---|---|
| Java Language (2510) | 01 Data Types and Operators, 02 Strings and Text, 03 Classes and Inheritance, 04 Interfaces, Enums and Records, 05 Exceptions |
| Collections and Functional Java (2520) | 06 Generics, 07 Collections, 08 Lambdas and Streams |
| Concurrency and the JVM (2530) | 09 Concurrency, 10 JVM and Memory |
| Standard Library (2540) | 11 Date and Time, 12 Files and IO |

The focus suggestions of the topic follow the chapters, one each. Each one selects 29 to 40 chunks, mostly from its
chapter (checked with the embedding model).

The guide belongs to the topic Java, so a test or focus on Java finds chunks of the lessons and of the guide. The counts in
"Java" above are those of the lessons alone.

## Complete English Course

English Lessons (B1–B2) › Complete English Course (12500) has thirteen chapters with 368 pages, one per area. The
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

The focus suggestions of the topic follow the chapters, one each. Each one selects 25 to 40 chunks (checked
with the embedding model), most of them mainly from their chapter. The ones on clauses and on confused words also find many
chunks of other chapters.

The course belongs to the topic English Lessons, so a test or focus on that topic finds chunks of the lessons and of the
course. What "English Lessons" above says about the focus texts holds for the lessons alone.

## Complete AI Course

AI in Day-to-Day Work › Complete AI Course (11500) has fourteen chapters with 266 pages, one per area. The text is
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

The course belongs to the topic AI in Day-to-Day Work, so a test or focus on that topic finds chunks of the tutorials and
of the course. The counts in "AI in Day-to-Day Work" above are those of the tutorials alone.
