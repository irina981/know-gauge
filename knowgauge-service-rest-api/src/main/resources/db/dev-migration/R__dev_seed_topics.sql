-- R__dev_seed_topics.sql
-- Dev / demo seed: topic tree for tenant 1 (rerunnable). Every leaf topic gets documents from DevDocumentSeeder,
-- so the tree has no empty topics.
--
-- Four root topics, from the widest audience to the most specialised, the invented company last (display order set by
-- position, see the UPDATE below):
-- Generative and Responsible AI (11500): fourteen long chapters, one per area, in three sub-topics: How AI Works (11510),
--   Building with AI (11520), Responsible AI (11530)
-- English Grammar and Usage (12500): thirteen long chapters, one per area, in three sub-topics: Verbs (12510), Words and
--   Phrases (12520), Sentences and Usage (12530)
-- Core Java (2500): twelve chapters of about 20 pages, one per area, in four sub-topics: Java Language (2510),
--   Collections and Functional Java (2520), Concurrency and the JVM (2530), Standard Library (2540)
-- Corvane Systems (demo company) (6000): all content about the invented company
-- ├── Employee Onboarding & Compliance (7000): policy pack (7100-7600)
-- └── Office Guides (9000): one guide per office, Rotterdam (9100), Lisbon (9200), Kraków (9300), for FOCUSED tests
--
-- The office guides use the same sections in each document, so a balanced test covers all of them and a
-- FOCUSED test on one section picks it from every document (see demo-content/README.md).
--
-- Notes:
--  - Fixed ids keep the references in DevDocumentSeeder stable.
--  - path is '/' + ancestor ids + own id, and is updated on conflict so re-parented topics stay consistent.
--  - Audit columns: created_by = updated_by = 1, timestamps = now().

INSERT INTO topics (
  id,
  parent_id,
  tenant_id,
  name,
  description,
  path,
  created_by,
  updated_by,
  created_at,
  updated_at
)
VALUES
  -- Corvane Systems (root): an invented software company. Everything below is fictional demo content.
  (6000, NULL, 1, 'Corvane Systems (demo company)', 'Demo content about Corvane Systems, an invented software company: its workplace policies and office guides. All names, places, numbers and contacts are fictional.', '/6000', 1, 1, now(), now()),

  -- Employee Onboarding & Compliance
  (7000, 6000, 1, 'Employee Onboarding & Compliance', 'Workplace policy training for new and existing Corvane employees', '/6000/7000', 1, 1, now(), now()),
  (7100, 7000, 1, 'Code of Conduct & Ethics', 'Code of Conduct, conflicts of interest, gifts, hospitality and anti-bribery', '/6000/7000/7100', 1, 1, now(), now()),
  (7200, 7000, 1, 'Information Security', 'Acceptable use, passwords and MFA, phishing, data classification', '/6000/7000/7200', 1, 1, now(), now()),
  (7300, 7000, 1, 'Data Privacy (GDPR Basics)', 'Personal data, GDPR principles, data subject rights and breach response', '/6000/7000/7300', 1, 1, now(), now()),
  (7400, 7000, 1, 'Respect at Work', 'Anti-harassment, equal opportunity and speaking up', '/6000/7000/7400', 1, 1, now(), now()),
  (7500, 7000, 1, 'Health & Safety', 'Fire evacuation, office safety, ergonomics and home workstations', '/6000/7000/7500', 1, 1, now(), now()),
  (7600, 7000, 1, 'Working at Corvane', 'Remote and hybrid work, travel and expenses, leave and time off', '/6000/7000/7600', 1, 1, now(), now()),

  -- Office Guides (for FOCUSED tests). Every guide has the same four clearly different sections: fire evacuation,
  -- parking and commuting, kitchen and coffee, meeting rooms and visitors.
  (9000, 6000, 1, 'Office Guides', 'Practical guides to the Corvane offices: fire evacuation, parking, kitchen and meeting rooms', '/6000/9000', 1, 1, now(), now()),
  (9100, 9000, 1, 'Rotterdam Office', 'Corvane headquarters in the Maaskade Tower', '/6000/9000/9100', 1, 1, now(), now()),
  (9200, 9000, 1, 'Lisbon Office', 'Corvane office in the Casa do Rio building', '/6000/9000/9200', 1, 1, now(), now()),
  (9300, 9000, 1, 'Kraków Office', 'Corvane office in the Wawel Business Park', '/6000/9000/9300', 1, 1, now(), now()),

  -- Core Java, Generative and Responsible AI and English Grammar and Usage (roots): much longer documents than the other
  -- sets, so there is enough text for many tests and for learning paths with several areas.
  -- Core Java: sources in demo-content/java-guide
  (2500, NULL, 1, 'Core Java', 'Java 21 in twelve chapters: the language, collections and streams, concurrency, the JVM and the standard library', '/2500', 1, 1, now(), now()),
  (2510, 2500, 1, 'Java Language', 'Data types, strings, classes, interfaces, enums, records, sealed types and exceptions', '/2500/2510', 1, 1, now(), now()),
  (2520, 2500, 1, 'Collections and Functional Java', 'Generics, collections, lambdas, streams and Optional', '/2500/2520', 1, 1, now(), now()),
  (2530, 2500, 1, 'Concurrency and the JVM', 'Threads and concurrency, JVM memory and garbage collection', '/2500/2530', 1, 1, now(), now()),
  (2540, 2500, 1, 'Standard Library', 'Date and time, files, input/output and serialization', '/2500/2540', 1, 1, now(), now()),

  -- Generative and Responsible AI: UK government guidance (Open Government Licence) and Microsoft's Generative AI for Beginners (MIT),
  -- sources in demo-content/ai-course
  (11500, NULL, 1, 'Generative and Responsible AI', 'AI in fourteen chapters: how AI works, building with AI and using it responsibly', '/11500', 1, 1, now(), now()),
  (11510, 11500, 1, 'How AI Works', 'Fields of AI, generative AI, large language models, choosing and fine-tuning models', '/11500/11510', 1, 1, now(), now()),
  (11520, 11500, 1, 'Building with AI', 'Prompt engineering, search and RAG, agents, applications, projects and case studies', '/11500/11520', 1, 1, now(), now()),
  (11530, 11500, 1, 'Responsible AI', 'Security, ethics, fairness, privacy and law, governance and assurance', '/11500/11530', 1, 1, now(), now()),

  -- English Grammar and Usage: articles of VOA Learning English (public domain, sources in demo-content/english-course)
  (12500, NULL, 1, 'English Grammar and Usage', 'English in thirteen chapters: grammar, commonly confused words and everyday conversation', '/12500', 1, 1, now(), now()),
  (12510, 12500, 1, 'Verbs', 'Tenses, modal verbs, conditionals, passive and reported speech, gerunds and infinitives, phrasal verbs', '/12500/12510', 1, 1, now(), now()),
  (12520, 12500, 1, 'Words and Phrases', 'Nouns, articles and quantifiers, pronouns, adjectives and adverbs, prepositions', '/12500/12520', 1, 1, now(), now()),
  (12530, 12500, 1, 'Sentences and Usage', 'Clauses and questions, commonly confused words, everyday conversation', '/12500/12530', 1, 1, now(), now())
ON CONFLICT (id) DO UPDATE
SET parent_id   = EXCLUDED.parent_id,
    name        = EXCLUDED.name,
    description = EXCLUDED.description,
    path        = EXCLUDED.path,
    updated_by  = 1,
    updated_at  = now();

-- Display order of the root topics and of the sub-topics of the long guides. Other topics have no position and sort by
-- name.
UPDATE topics
SET position = CASE id
                 WHEN 11500 THEN 1  -- Generative and Responsible AI
                 WHEN 12500 THEN 2  -- English Grammar and Usage
                 WHEN 2500 THEN 3   -- Core Java
                 WHEN 6000 THEN 4   -- Corvane Systems (demo company)
                 WHEN 2510 THEN 1   -- Java Language
                 WHEN 2520 THEN 2   -- Collections and Functional Java
                 WHEN 2530 THEN 3   -- Concurrency and the JVM
                 WHEN 2540 THEN 4   -- Standard Library
                 WHEN 11510 THEN 1  -- How AI Works
                 WHEN 11520 THEN 2  -- Building with AI
                 WHEN 11530 THEN 3  -- Responsible AI
                 WHEN 12510 THEN 1  -- Verbs
                 WHEN 12520 THEN 2  -- Words and Phrases
                 WHEN 12530 THEN 3  -- Sentences and Usage
               END
WHERE id IN (6000, 11500, 12500, 2500, 2510, 2520, 2530, 2540,
             11510, 11520, 11530, 12510, 12520, 12530);

-- Re-parenting seed topics changes their paths. Rebuild the paths of all their descendants (including topics
-- created by users under a seed topic) from parent_id, so path-prefix queries keep working.
WITH RECURSIVE tree AS (
  SELECT id, '/' || id AS path FROM topics WHERE parent_id IS NULL
  UNION ALL
  SELECT c.id, tree.path || '/' || c.id FROM topics c JOIN tree ON c.parent_id = tree.id
)
UPDATE topics t
SET path = tree.path
FROM tree
WHERE t.id = tree.id
  AND t.path IS DISTINCT FROM tree.path;

-- Topics that are no longer part of the seed. Remove them from existing databases, but only while nothing
-- (documents, tests, child topics outside this list) is attached to them. Leaves go first, then their parents.
-- Algorithms for Coding Interviews (5000-5400) was removed for now; its sources stay in demo-content/algorithms.
-- The first System Design sub-topics (3100-3300) were replaced by five lesson sub-topics (3010-3050), and those by
-- the lessons directly in System Design. Java (2000, before that 2100, 2200 and 4000), AI in Day-to-Day Work
-- (11000-11400) and English Lessons (12000-12400) were replaced by Core Java, Generative and Responsible AI and
-- English Grammar and Usage.
-- Gradovi Srbije (10000-10400) and Programming (1100) with System Design (3000) were removed. Topics that still hold
-- documents stay until these are deleted in the Library; resetting the local database is easier
-- (local-development/README.md).
DELETE FROM topics t
WHERE t.id IN (2100, 2200, 2300, 3010, 3020, 3030, 3040, 3050, 3100, 3200, 3300, 4000, 5100, 5200, 5300, 5400, 6100, 6200,
               2000, 3000, 10100, 10200, 10300, 10400, 11010, 11020, 11030, 11100, 11200, 11300, 11400, 12100, 12200, 12300, 12400)
  AND NOT EXISTS (SELECT 1 FROM topics c WHERE c.parent_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM documents d WHERE d.topic_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM test_covered_topics tc WHERE tc.topic_id = t.id);

DELETE FROM topics t
WHERE t.id IN (1100, 5000, 6000, 10000, 11000, 12000)
  AND NOT EXISTS (SELECT 1 FROM topics c WHERE c.parent_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM documents d WHERE d.topic_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM test_covered_topics tc WHERE tc.topic_id = t.id);

-- The former root "Knowledge Library" (1000). Programming and Employee Onboarding & Compliance were moved to the
-- top level above, so it is empty unless a user added topics, documents or tests to it; then it stays.
DELETE FROM topics t
WHERE t.id = 1000
  AND NOT EXISTS (SELECT 1 FROM topics c WHERE c.parent_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM documents d WHERE d.topic_id = t.id)
  AND NOT EXISTS (SELECT 1 FROM test_covered_topics tc WHERE tc.topic_id = t.id);
