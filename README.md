# KMI-30 Long-Term Shariah Scanner

Includes both the **GitHub Pages web scanner** (`index.html`) and the **native Android app** (Kotlin + Jetpack Compose).

## Key Features (Web & Android)

- **KMI-30 Exclusive Universe**: Screens the 30 KMI-30 stocks across 15 sectors.
- **Quality Compounder Preset (Default)**: Emphasizes ROE, earnings growth, cash conversion, balance-sheet safety, and macro/FX fit (`Prof 40% / Safety 20% / Val 15% / Macro 15% / Div 10%`).
- **Liquidity Filter & Safe Top Pick**: Min daily traded value filter (default `≥ PKR 1 Cr`), traded value display on every row/card, and `Top Long-Term Pick` restricted to `investable` + liquid stocks.
- **Cyclical P/E Guardrail**: Caps ultra-low P/E (`< 4.5x`) in cyclical sectors (`Refinery`, `Automobile Assembler`, `Sugar`, `Engineering & Steel`) with a warning badge and explanation.
- **Bank-Aware Scoring & Macro Flags**: Evaluates Islamic banks separately from industrial Debt/Equity, flags `low_base`, `check_one_off_dividend`, and `extreme_fcf_ratio`, and applies circular-debt/importer penalties.
- **Android GitHub Auto-Refresh**: Automatically fetches the latest `psx_data.json` from GitHub with offline caching and configurable HTTPS raw URL.
- **Daily Data Workflow**: `.github/workflows/daily_update.yml` runs `update_psx_data.py` Mon–Fri after PSX market close to update `psx_data.json`.

> Rule-based screening tool, not financial advice. Verify data and Shariah status before investing.
