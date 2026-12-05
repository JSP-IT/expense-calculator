-- Amounts and percentages are stored as decimal text (for example '1250.50'), never as floating point.

CREATE TABLE settings (
  key   TEXT PRIMARY KEY,
  value TEXT NOT NULL
);

CREATE TABLE categories (
  id    INTEGER PRIMARY KEY,
  name  TEXT NOT NULL UNIQUE COLLATE NOCASE,
  color INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE scenarios (
  id                       INTEGER PRIMARY KEY,
  name                     TEXT NOT NULL,
  description              TEXT NOT NULL DEFAULT '',
  expected_monthly_revenue TEXT NOT NULL DEFAULT '0',
  sales_vat_rate           TEXT NOT NULL DEFAULT '25.5',
  vat_registered           INTEGER NOT NULL DEFAULT 1,
  target_monthly_profit    TEXT NOT NULL DEFAULT '0',
  average_sale_price       TEXT,
  created_at               TEXT NOT NULL,
  updated_at               TEXT NOT NULL
);

CREATE TABLE expenses (
  id                 INTEGER PRIMARY KEY,
  scenario_id        INTEGER NOT NULL REFERENCES scenarios (id) ON DELETE CASCADE,
  category_id        INTEGER REFERENCES categories (id) ON DELETE SET NULL,
  name               TEXT NOT NULL,
  type               TEXT NOT NULL CHECK (type IN ('FIXED', 'VARIABLE')),
  amount             TEXT NOT NULL DEFAULT '0',
  period             TEXT NOT NULL CHECK (period IN ('MONTHLY', 'QUARTERLY', 'ANNUAL')),
  payment_month      INTEGER NOT NULL DEFAULT 1 CHECK (payment_month BETWEEN 1 AND 12),
  vat_rate           TEXT NOT NULL DEFAULT '0',
  includes_vat       INTEGER NOT NULL DEFAULT 0,
  percent_of_revenue TEXT NOT NULL DEFAULT '0',
  included           INTEGER NOT NULL DEFAULT 1,
  notes              TEXT NOT NULL DEFAULT '',
  position           INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX expenses_scenario ON expenses (scenario_id, position);
CREATE INDEX expenses_category ON expenses (category_id);
