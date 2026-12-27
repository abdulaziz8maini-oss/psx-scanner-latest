# PSX Long-Term Shariah Scanner (Android)

Native Kotlin + Jetpack Compose rewrite of **PSX Long-Term Shariah Scanner**.

## Features

- **Stock Screener**: Loads the bundled `psx_data.json` dataset (131 Shariah-compliant PSX stocks) and supports importing updated `psx_data.json` files via Android's document picker.
- **Exact Rule-Based Scoring Engine**: Bank-aware Valuation (P/E & P/B), Profitability/Growth/Cash Conversion (`low_base` & `extreme_fcf_ratio` handling), Safety (ROA/NPL/CASA/CAR for banks; Debt/Equity for non-banks), Dividend Yield (`check_one_off_dividend` cap), Macro & FX Fit, and Circular Debt / Importer penalties.
- **Filtering, Sorting & Custom Weights**: Search by symbol/company/group, filter by sector/status/KMI-30/USD hedge/low debt/high dividend/no circular debt, pick strategy presets, adjust 5 pillar weight sliders (`0%–50%`), and sort across 11 metrics.
- **Stock Detail Sheet**: Status rationale, badges, key metrics grid, 5 pillar progress bars, rule-based strengths & risks, data provenance, and direct links to PSX Data Portal and TradingView.
- **Sector Matrix**: Aggregates Shariah stocks by sector with average score, top pick, average dividend yield, average P/E, rate/USD impacts, and key risks.
- **5-Year SIP Planner**: Monthly compounding & dividend reinvestment calculator with live KPI readouts and principal-vs-profit breakdown.

## Notes

- Daily automated scraping previously lived in `update_psx_data.py` (GitHub Actions); export updated `psx_data.json` files externally and load them with **Upload JSON** in the app header.
- Rule-based screening tool, not financial advice. Verify data and Shariah status before investing.
