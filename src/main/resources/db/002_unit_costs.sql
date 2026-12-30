-- What one hour or one unit costs: chosen expenses of a scenario divided by the hours or units of a month.
-- The uid is the cost's stable identifier in exported files; it never changes and is never reused.

CREATE TABLE unit_costs (
  id              INTEGER PRIMARY KEY,
  uid             TEXT NOT NULL UNIQUE,
  scenario_id     INTEGER NOT NULL REFERENCES scenarios (id) ON DELETE CASCADE,
  name            TEXT NOT NULL,
  kind            TEXT NOT NULL CHECK (kind IN ('HOUR', 'UNIT')),
  unit            TEXT NOT NULL,
  units_per_month TEXT NOT NULL
);

CREATE TABLE unit_cost_expenses (
  unit_cost_id INTEGER NOT NULL REFERENCES unit_costs (id) ON DELETE CASCADE,
  expense_id   INTEGER NOT NULL REFERENCES expenses (id) ON DELETE CASCADE,
  PRIMARY KEY (unit_cost_id, expense_id)
);

CREATE INDEX unit_costs_scenario ON unit_costs (scenario_id);
CREATE INDEX unit_cost_expenses_expense ON unit_cost_expenses (expense_id);
