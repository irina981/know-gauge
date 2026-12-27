-- "Avoid repeats" is now a choice of the author, off by default (KG-98). Until now the option had no effect although it
-- was saved as on, so the existing tests are set to off.
ALTER TABLE tests
    ALTER COLUMN avoid_repeats SET DEFAULT FALSE;

UPDATE tests
SET avoid_repeats = FALSE;
