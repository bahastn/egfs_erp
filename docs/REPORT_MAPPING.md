# Report Mapping

All 589 report definitions are inventoried in `traceability/reports.csv`: 296 active, 287 English and 6 country variants. Variants remain separate until byte/logic equivalence is proven.

## Matrix contents

Each row records variant, original path/caption/hash, inferred module and basis, numeric command candidate (where applicable), QRC/QRI companions, datasets, queries, field definitions, script operation count, referenced tables, recovered SQL, implementation status and verification status.

Numeric command candidates are explicitly marked inferred. A report number is not treated as a confirmed dispatcher mapping without command/runtime evidence. Empty captions and SQL remain empty; they are not filled by guesswork.

The source addendum records 5,105 report-specific operations, including 1,337 procedure declarations, 449 `BeforeBandPrint`, 275 `AfterBandPrint`, 178 lookups, 414 table operations and 90 application commands. These operations are the basis for future executable specifications.

## Migration process per report

1. Identify business purpose and original variant/family.
2. Convert QRI filters/options into a typed parameter DTO and validation.
3. Recover SQL, table/memtable sources, master/detail links and data transformations.
4. Convert QRC procedures and band events into tested Java calculations.
5. Reproduce grouping, sorting, page/band visibility, headers, footers, totals and zoom/drill-through behavior.
6. Implement JasperReports template and HTML/PDF/XLS/print adapters.
7. Test Arabic/English and country-specific behavior independently.
8. Compare against original rendered output using controlled synthetic fixtures; record fonts and printer differences.

A compiled JRXML file alone is not report completion. Calculations and outputs must pass golden comparisons or remain explicitly unverified.

## Report families and order

| Order | Family | Representative recovered evidence |
|---:|---|---|
| 1 | Chart, trial balance, ledgers and statements | 1.QR2, 10.QR2 and related variants |
| 2 | Item catalog, balances, valuation and production | 100–248 families |
| 3 | Invoices, delivery notes and orders | 250–333 families and named invoice reports |
| 4 | Users and administration | 335–339 family |
| 5 | Cheques, banks and cash flow | 340–363 family |
| 6 | Tax, VAT, customs and payroll | 364+ families and country variants |
| 7 | Receipts/payments and treasury | 380+ family |
| 8 | Parties, POS and named special reports | Named QR2/QRC/QRI definitions |

## Known report rules requiring tests

- Invoice report titles use invoice types 10, 11, 12 and 13 in the recovered title logic.
- Cancellation display and VAT-inclusive unit-price captions are conditional.
- Item type 42 forces report variable N10 to zero in the invoice script context.
- Amount-in-words uses main currency and net total.
- Aging labels use configured periods with 30-day defaults and account/dealer-specific paths.
- Trial-balance variants alter initial-balance placement, account filters, currency behavior and hierarchy aggregation.

These are report-specific rules and must not be generalized to all modules without additional evidence.

No original report is currently marked implemented or output-verified.
