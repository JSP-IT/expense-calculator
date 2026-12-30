# Calculation and rounding rules

This page explains how Expense Calculator turns the expenses and revenue assumptions of a scenario into its key
figures. The implementation is in
[`Calculator.kt`](../src/main/kotlin/fi/jspit/expensecalculator/domain/Calculator.kt), and the tests in
[`CalculatorTest.kt`](../src/test/kotlin/fi/jspit/expensecalculator/CalculatorTest.kt) check every rule below.

> The results are estimates for planning, based on the values you enter. They are not certified accounting,
> financial or tax advice. Income taxes, financing decisions and price changes are not modelled.

## Two kinds of expenses

| Kind | Entered as | Examples |
|---|---|---|
| **Fixed** | An amount per month, quarter or year | Rent, salaries, insurance, accounting, software |
| **Variable** | A percentage of net revenue | Materials and goods, packaging, card payment fees, commissions |

An expense can be excluded from the calculations without deleting it, to try a scenario without it.

## Monthly figures

- **Monthly equivalent of a fixed expense** = amount ÷ months in its period (1, 3 or 12).
  A quarterly fee of 450 € counts as 150 € per month, an annual insurance of 1 450 € as 120.833… € per month.
- **Fixed costs per month** = the sum of the monthly equivalents.
- **Variable share** = the sum of the variable percentages (31 % + 2.5 % + 1.2 % = 34.7 %).
- **Variable costs per month** = expected net revenue × variable share.
- **Operating costs per month** = fixed costs + variable costs. **Per year** = 12 × that.
- **Average monthly costs**: because quarterly and annual costs are spread evenly, the operating costs per month
  are also the average month. The *Payments by month* chart shows when the money actually leaves: quarterly
  costs in their payment months (for example February, May, August and November) and annual costs in one month.
  Its average equals the operating costs per month.

## VAT

Every fixed expense has a VAT rate and says whether its amount includes VAT.

- A **VAT-registered** business deducts the VAT of its purchases, so the cost is the amount **without VAT**:
  amount ÷ (1 + rate) when the amount includes VAT.
- A business that is **not VAT registered** pays the VAT as part of the cost, so the cost is the amount
  **including VAT**: amount × (1 + rate) when the amount does not include VAT.
- Revenue is always entered **without VAT**. For a registered business, the revenue requirement is also shown
  including the sales VAT rate of the scenario.

The VAT rates offered in the editor are a setting (by default the Finnish rates of 2026: 25.5 %, 13.5 %, 10 %
and 0 %). Check the rates that apply to you.

## Break-even and revenue requirement

- **Contribution margin** = 1 − variable share: the part of each euro of revenue that is left to cover fixed
  costs and profit.
- **Break-even revenue per month** = fixed costs per month ÷ contribution margin. At this revenue the profit is
  zero.
- **Break-even sales** = break-even revenue ÷ average sale, **rounded up** to whole sales (shown when the
  scenario has an average sale price).
- **Revenue needed for the target profit** = (fixed costs + target profit) ÷ contribution margin.
- **Profit per month** = expected revenue − operating costs. **Profit margin** = profit ÷ expected revenue.
- **Margin of safety** = (expected revenue − break-even revenue) ÷ expected revenue: how far sales may fall
  before there is a loss.
- If the variable share is 100 % or more, every extra sale costs at least as much as it brings in. There is no
  break-even point, and the app says so instead of showing a number.

## Unit costs

A unit cost tells what one hour, piece, delivery or other unit costs. It is counted from the expenses that you choose:

- **Monthly cost** = the sum of the chosen expenses per month, counted as above: fixed ones as monthly equivalents, with or
  without VAT as the scenario says, and variable ones as their share of the **expected revenue**. Excluded expenses are left
  out.
- **Unit cost** = monthly cost ÷ hours or units per month, rounded once to **4 decimals**, half away from zero.

**Example:** a salary, employer contributions, a van and insurance of 4 670 € together, and 140 hours that can be invoiced:
4 670 ÷ 140 = 33.35714… → **33.3571 €** per hour. For an hourly cost, count the hours you can invoice rather than all working
hours; otherwise the quotations do not cover the rest.

A unit cost is not a price: it has no profit in it, and an expense that belongs to no unit cost is not covered by any. The
export for a quotation tells whether the costs include VAT (`vatIncluded` is true only for a business that is not VAT
registered) and the VAT rate, when all the chosen expenses have the same one. See
[the unit cost file](https://github.com/JSP-IT/quotation-calculator/blob/main/docs/unit-cost-file.md).

## Comparing scenarios

The comparison calculates each scenario on its own and shows the key figures side by side. Differences are
calculated against the first chosen scenario (the baseline) from unrounded values.

## Decimal arithmetic and rounding

- Money and percentages are stored and calculated as exact decimal numbers (`BigDecimal`), never as binary
  floating point. In the database they are stored as decimal text.
- Inputs accept at most 2 decimals for money and 4 decimals for percentages.
- Intermediate results keep full precision. Divisions (monthly equivalents, VAT, break-even) are calculated with
  34 significant digits.
- Only displayed and exported values are rounded: money to cents, unit costs to 4 decimals, percentages to one decimal, half away from
  zero (0.005 → 0.01 and −0.005 → −0.01). Break-even sales are rounded up.
- Because totals are calculated before rounding, a total can differ by a cent from the sum of the rounded rows
  shown above it. Twelve monthly equivalents of a 100 € annual cost (8.333… € each) still add up to exactly
  100.00 €.

## Worked example

The example data (*Settings → Load example data*) contains a small café. Its current scenario:

| | |
|---|---|
| Fixed costs per month | 10 184.83 € |
| Variable share | 31 % + 2.5 % + 1.2 % = 34.7 % |
| Contribution margin | 65.3 % |
| Break-even revenue | 10 184.83 ÷ 0.653 = **15 596.99 €** per month |
| Average sale 8.90 € | 15 596.99 ÷ 8.90 = 1 752.5 → **1 753 sales** per month |
| Expected revenue | 16 500.00 € |
| Operating costs | 10 184.83 + 0.347 × 16 500 = 15 910.33 € |
| Profit | 16 500.00 − 15 910.33 = **589.67 €** per month (3.6 %) |
| Margin of safety | (16 500 − 15 596.99) ÷ 16 500 = 5.5 % |
| Revenue for a 1 500 € profit | (10 184.83 + 1 500) ÷ 0.653 = **17 894.08 €**, with 13.5 % VAT 20 309.78 € |

Hiring a second employee raises the fixed costs to 11 509.83 € and the break-even revenue to 17 626.08 €; with the
expected 20 500 € of revenue, the profit grows to 1 876.67 € per month.
