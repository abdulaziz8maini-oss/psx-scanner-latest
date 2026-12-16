import datetime
import json
import math
import os
import sys
import requests
from bs4 import BeautifulSoup

# Minimum Market Cap: PKR 5 Billion
MIN_MARKET_CAP_PKR = 5_000_000_000

# Official KMI-30 constituent fallback list (effective 9 Dec 2026)
KMI30_FALLBACK_AS_OF = "2026-12-09"
KMI30_FALLBACK = {
    "AIRLINK", "ATRL", "CNERGY", "DGKC", "EFERT", "ENGROH", "FATIMA",
    "FCCL", "FFC", "FFL", "GHNI", "HUBC", "LUCK", "MARI", "MEBL",
    "MLCF", "MTL", "NCPL", "NML", "NRL", "OGDC", "PAEL", "PIBTL",
    "PPL", "PRL", "PSO", "SAZEW", "SEARL", "SNGP", "SYS"
}

PKT_TZ = datetime.timezone(datetime.timedelta(hours=5))

SYMBOL_SECTOR_MAP = {
    # Commercial Banks
    "MEBL": "Commercial Banks", "MCB": "Commercial Banks", "UBL": "Commercial Banks",
    "HBL": "Commercial Banks", "BAFL": "Commercial Banks", "BAHL": "Commercial Banks",
    "ABL": "Commercial Banks", "BOP": "Commercial Banks", "FABL": "Commercial Banks",
    "AKBL": "Commercial Banks", "NBP": "Commercial Banks", "SNBL": "Commercial Banks",
    "BIPL": "Commercial Banks", "SCBPL": "Commercial Banks", "JSBL": "Commercial Banks",
    # Holding & Real Estate
    "ENGROH": "Holding",
    "JVDC": "Real Estate", "DCR": "Real Estate",
    # Oil & Gas Exploration
    "OGDC": "Oil & Gas Exploration", "PPL": "Oil & Gas Exploration",
    "MARI": "Oil & Gas Exploration", "POL": "Oil & Gas Exploration",
    # Oil & Gas Marketing, Refineries & Logistics
    "PSO": "Oil & Gas Marketing", "APL": "Oil & Gas Marketing",
    "WAFI": "Oil & Gas Marketing", "SNGP": "Oil & Gas Marketing", "SSGC": "Oil & Gas Marketing",
    "ATRL": "Refinery", "NRL": "Refinery", "PRL": "Refinery", "CNERGY": "Refinery",
    "PIBTL": "Transport & Logistics",
    # Fertilizer
    "FFC": "Fertilizer", "EFERT": "Fertilizer", "FATIMA": "Fertilizer",
    # Cement
    "LUCK": "Cement", "DGKC": "Cement", "MLCF": "Cement", "FCCL": "Cement",
    "CHCC": "Cement", "PIOC": "Cement", "KOHC": "Cement", "ACPL": "Cement",
    "BWCL": "Cement", "GWLC": "Cement", "THCCL": "Cement",
    # Power Generation & Distribution
    "HUBC": "Power Generation & Distribution", "KEL": "Power Generation & Distribution",
    "KAPCO": "Power Generation & Distribution", "NCPL": "Power Generation & Distribution",
    "NPL": "Power Generation & Distribution", "LPL": "Power Generation & Distribution",
    "PKGP": "Power Generation & Distribution", "SPWL": "Power Generation & Distribution",
    # Technology & Communication
    "SYS": "Technology & Communication", "TRG": "Technology & Communication",
    "AVN": "Technology & Communication", "AIRLINK": "Technology & Communication",
    "PTC": "Technology & Communication", "HUMNL": "Technology & Communication",
    "NETSOL": "Technology & Communication", "OCTOPUS": "Technology & Communication",
    # Pharmaceuticals
    "GLAXO": "Pharmaceuticals", "SEARL": "Pharmaceuticals", "ABOT": "Pharmaceuticals",
    "HINOON": "Pharmaceuticals", "CPHL": "Pharmaceuticals", "FEROZ": "Pharmaceuticals",
    "AGP": "Pharmaceuticals", "BFBIO": "Pharmaceuticals", "HALEON": "Pharmaceuticals",
    # Textile Composite
    "ILP": "Textile Composite", "NML": "Textile Composite", "NCL": "Textile Composite",
    "GATM": "Textile Composite", "KTML": "Textile Composite", "TOWL": "Textile Composite",
    "FML": "Textile Composite",
    # Automobile Assembler
    "INDU": "Automobile Assembler", "HCAR": "Automobile Assembler",
    "MTL": "Automobile Assembler", "SAZEW": "Automobile Assembler",
    "GAL": "Automobile Assembler", "GHNI": "Automobile Assembler",
    "DFML": "Automobile Assembler", "HINO": "Automobile Assembler",
    # Sugar
    "SHSML": "Sugar", "KPUS": "Sugar", "AABS": "Sugar", "ALNRS": "Sugar",
    "MRNS": "Sugar", "MIRKS": "Sugar", "SASML": "Sugar", "BAFS": "Sugar", "JSML": "Sugar",
    # Food
    "NESTLE": "Food", "UPFL": "Food", "FCEPL": "Food", "NATF": "Food",
    "FFL": "Food", "TOMCL": "Food", "MFFL": "Food",
    # Chemicals (remaining chemical & household/consumer chemical companies)
    "COLG": "Chemicals", "TREET": "Chemicals", "UNITY": "Chemicals",
    "EPCL": "Chemicals", "LOTCHEM": "Chemicals", "DOL": "Chemicals",
    "ICI": "Chemicals", "LCI": "Chemicals", "PKGS": "Chemicals",
    # Engineering & Steel / Glass
    "MUGHAL": "Engineering & Steel", "ISL": "Engineering & Steel",
    "ASTL": "Engineering & Steel", "INIL": "Engineering & Steel",
    "PAEL": "Engineering & Steel", "WAVES": "Engineering & Steel",
    "TGL": "Glass & Ceramics", "GHGL": "Glass & Ceramics",
}

# Hand-written qualitative metadata (placed strictly inside "notes"; never overrides measured values)
PSX_METADATA = {
    "MEBL": {"group": "Noor Financial / Islamic", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 15, "moat": "Strongest Islamic Retail Banking Deposit Moat"},
    "FABL": {"group": "Faysal / Ithmaar", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 7, "moat": "Full-Fledged Converted Islamic Bank"},
    "MCB": {"group": "Nishat / Mansha", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 18, "moat": "High Current Account Mix & Consistent Dividends"},
    "UBL": {"group": "Bestway Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 15, "moat": "Strong Treasury & Digital Banking"},
    "HBL": {"group": "Aga Khan Fund (AKFED)", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 14, "moat": "Largest Branch Network & Intl Presence"},
    "BAFL": {"group": "Abu Dhabi Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 12, "moat": "Strong Retail & Consumer Financing Franchise"},
    "BAHL": {"group": "Habib Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 16, "moat": "Strong Trade Finance & Low NPLs"},
    "SYS": {"group": "Systems Group", "circularDebtRisk": False, "usdHedge": "Strong Exporter", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 10, "moat": "Largest Pakistani IT Exporter (USD Revenue)"},
    "EFERT": {"group": "Engro Corp", "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 11, "moat": "Pricing Power & Strong Urea Distribution"},
    "FFC": {"group": "Fauji Foundation", "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 20, "moat": "Urea Market Leader & High Cash Reserves"},
    "FATIMA": {"group": "Fatima / Arif Habib", "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 12, "moat": "Diversified Fertilizer Product Mix"},
    "ENGROH": {"group": "Dawood / Engro", "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 15, "moat": "Premier Holding Co (Fertilizer, Petrochem, Energy, Telecom)"},
    "LUCK": {"group": "Yunus Brothers (YB)", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "div_streak_years": 5, "moat": "Diversified Conglomerate (Cement, Auto, Power, Pharma)"},
    "MLCF": {"group": "Kohinoor / Saigol", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "div_streak_years": 2, "moat": "Low-Cost North Cement Producer + Hospital Diversification"},
    "FCCL": {"group": "Fauji Foundation", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "div_streak_years": 4, "moat": "Top-3 Cement Capacity & Solar Power Cost Savings"},
    "DGKC": {"group": "Nishat / Mansha", "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Low-Rate Positive", "ocfQuality": "Medium", "div_streak_years": 3, "moat": "Major Cement Producer + Equity Portfolio"},
    "CHCC": {"group": "Ghulam Faruque Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "div_streak_years": 6, "moat": "Efficient North Cement Producer"},
    "OGDC": {"group": "Govt of Pakistan", "circularDebtRisk": True, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "Medium (Receivables)", "div_streak_years": 18, "moat": "Largest Reserves; USD-linked Wellhead Pricing"},
    "PPL": {"group": "Govt of Pakistan", "circularDebtRisk": True, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "Medium (Receivables)", "div_streak_years": 12, "moat": "Major Gas Producer; Gas Tariff Reforms"},
    "MARI": {"group": "Fauji / Govt", "circularDebtRisk": False, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 15, "moat": "Lowest Finding Cost & Lower Circular Debt Exposure"},
    "POL": {"group": "Attock Group", "circularDebtRisk": False, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 18, "moat": "Clean Balance Sheet Oil Producer & High Dividend"},
    "HUBC": {"group": "Mega Conglomerate", "circularDebtRisk": True, "usdHedge": "USD Indexed Tariff", "rateImpact": "Neutral", "ocfQuality": "Medium (Receivables)", "div_streak_years": 10, "moat": "Largest IPP + Coal/Thar & EV Diversification"},
    "PSO": {"group": "Govt of Pakistan", "circularDebtRisk": True, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "Low (Receivables)", "div_streak_years": 6, "moat": "Largest OMC Network; Exposed to Circular Debt"},
    "APL": {"group": "Attock Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 16, "moat": "Debt-Free Oil Marketing Co & Consistent Payouts"},
    "COLG": {"group": "Lakson Group", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 15, "moat": "Dominant Consumer Brands & Pricing Power"},
    "GLAXO": {"group": "Haleon / GSK Global", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 8, "moat": "Strong Pharma Brands + Deregulation Benefit"},
    "ABOT": {"group": "Abbott Global", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 15, "moat": "Multinational Pharma & Nutrition Leader"},
    "HINOON": {"group": "Highnoon / Route 2", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Neutral", "ocfQuality": "High", "div_streak_years": 12, "moat": "Fast-Growing Specialty Pharma"},
    "ILP": {"group": "Interloop Group", "circularDebtRisk": False, "usdHedge": "Strong Exporter", "rateImpact": "Low-Rate Positive", "ocfQuality": "Medium", "div_streak_years": 6, "moat": "Global Hosiery & Apparel Exporter"},
    "MTL": {"group": "Sikandar Mustafa", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "div_streak_years": 16, "moat": "Dominant Tractor Market Share"},
    "SAZEW": {"group": "Sazgar Group", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "div_streak_years": 4, "moat": "Leader in Hybrid/NEV SUVs (Haval) & 3-Wheelers"},
    "AIRLINK": {"group": "Muzzaffar Hayat", "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Low-Rate Positive", "ocfQuality": "Medium", "div_streak_years": 3, "moat": "Leading Smartphone Assembler & Distributor"},
}

DPS_HEADERS = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
    "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
    "Accept-Language": "en-US,en;q=0.9",
}


def now_pkt_str():
    return datetime.datetime.now(PKT_TZ).strftime("%Y-%m-%d %I:%M %p PKT")


def clean_num(val, decimals=2):
    """Keep missing values as None instead of coercing to 0."""
    if val is None:
        return None
    try:
        num = float(val)
        if not math.isfinite(num):
            return None
        return round(num, decimals)
    except (TypeError, ValueError):
        return None


def is_non_common_share(name):
    n = (name or "").lower()
    blocked_terms = ("rights", "letter of right", "preference", "pref.", "warrant")
    return any(term in n for term in blocked_terms)


def load_previous_prices(filepath="psx_data.json"):
    if not os.path.exists(filepath):
        return {}
    try:
        with open(filepath, "r", encoding="utf-8") as f:
            prev = json.load(f)
        return {
            s["symbol"]: s["price"]
            for s in prev.get("stocks", [])
            if s.get("symbol") and s.get("price") is not None
        }
    except Exception:
        return {}


def fetch_psx_dps_prices():
    """Fetch official latest prices from PSX Data Portal Market Watch."""
    prices = {}
    fetched_at = now_pkt_str()
    try:
        r = requests.get("https://dps.psx.com.pk/market-watch", headers=DPS_HEADERS, timeout=15)
        if r.status_code == 200:
            fetched_at = now_pkt_str()
            soup = BeautifulSoup(r.text, "html.parser")
            for row in soup.select("table tbody tr"):
                cols = [c.get_text(strip=True) for c in row.find_all("td")]
                if len(cols) >= 8:
                    sym = cols[0].strip()
                    try:
                        prices[sym] = float(cols[7].replace(",", ""))
                    except ValueError:
                        pass
        else:
            print(f"PSX DPS Market Watch HTTP {r.status_code}")
        print(f"PSX DPS Market Watch fetched {len(prices)} symbols.")
    except Exception as e:
        print(f"PSX DPS price fallback triggered: {e}")
    return prices, fetched_at


def fetch_psx_shariah_lists(warnings):
    """Fetch live KMI-30 and KMI All Share lists; fall back cleanly if unavailable."""
    kmi30 = set()
    kmi_all = set()
    for idx_code, target_set in [("KMI30", kmi30), ("KMIALLSHR", kmi_all)]:
        try:
            r = requests.get(f"https://dps.psx.com.pk/indices/{idx_code}", headers=DPS_HEADERS, timeout=15)
            if r.status_code == 200:
                soup = BeautifulSoup(r.text, "html.parser")
                for row in soup.select("table tbody tr"):
                    cols = [c.get_text(strip=True) for c in row.find_all("td")]
                    if cols and cols[0]:
                        target_set.add(cols[0].strip())
            else:
                print(f"PSX {idx_code} HTTP {r.status_code}")
            print(f"PSX {idx_code} fetched {len(target_set)} constituents.")
        except Exception as e:
            print(f"PSX {idx_code} fetch warning: {e}")

    today_pkt = datetime.datetime.now(PKT_TZ).date()
    fallback_date = datetime.date.fromisoformat(KMI30_FALLBACK_AS_OF)

    if len(kmi30) >= 20:
        active_kmi30 = kmi30
        shariah_pool = kmi30 | kmi_all
        shariah_source = "KMI live list"
        shariah_as_of = today_pkt.isoformat()
    else:
        active_kmi30 = KMI30_FALLBACK
        shariah_pool = KMI30_FALLBACK | kmi_all
        shariah_source = "fallback list"
        shariah_as_of = KMI30_FALLBACK_AS_OF
        if (today_pkt - fallback_date).days > 183:
            warnings.append(
                f"Shariah fallback list (as of {KMI30_FALLBACK_AS_OF}) is older than 6 months."
            )

    return shariah_pool, active_kmi30, shariah_source, shariah_as_of


def map_psx_sector(sym, tv_sector, tv_industry):
    if sym in SYMBOL_SECTOR_MAP:
        return SYMBOL_SECTOR_MAP[sym]

    ind = (tv_industry or "").lower()
    sec = (tv_sector or "").lower()

    if "bank" in ind:
        return "Commercial Banks"
    if "insurance" in ind or "investment" in ind or "finance" in sec:
        return "Insurance & Financial Services"
    if "agricultural chemicals" in ind:
        return "Fertilizer"
    if "oil & gas production" in ind or "oil & gas exploration" in ind:
        return "Oil & Gas Exploration"
    if "oil refining" in ind or "oil & gas pipelines" in ind:
        return "Refinery" if "refin" in ind else "Oil & Gas Marketing"
    if "construction materials" in ind or "cement" in ind:
        return "Cement"
    if "electric utilities" in ind or "power" in ind or "utilities" in sec:
        return "Power Generation & Distribution"
    if "pharmaceutical" in ind or "biotech" in ind or "health technology" in sec:
        return "Pharmaceuticals"
    if "software" in ind or "information technology" in ind or "telecommunications" in ind or "technology" in sec:
        return "Technology & Communication"
    if "apparel" in ind or "textile" in ind:
        return "Textile Composite"
    if "motor vehicles" in ind or "auto" in ind:
        return "Automobile Assembler"
    if "steel" in ind or "metal" in ind or "electrical" in ind or "machinery" in ind:
        return "Engineering & Steel"
    if "sugar" in ind:
        return "Sugar"
    if "food" in ind or "beverage" in ind:
        return "Food"
    if "household" in ind or "personal" in ind or "chemical" in ind or "consumer" in sec:
        return "Chemicals"
    return tv_sector or "Other"


def fetch_tradingview_psx():
    url = "https://scanner.tradingview.com/pakistan/scan"
    ext_columns = [
        "name", "description", "sector", "industry", "close", "change",
        "market_cap_basic", "price_earnings_ttm", "price_book_fq",
        "price_book_ratio", "return_on_equity", "debt_to_equity",
        "dividends_yield_current", "earnings_per_share_diluted_yoy_growth_ttm",
        "free_cash_flow_margin_ttm", "net_margin", "return_on_assets",
        "earnings_per_share_basic_ttm", "dps_common_stock_prim_issue_fy",
        "price_52_week_low", "price_52_week_high", "Value.Traded"
    ]
    mid_columns = ext_columns[:17]
    core_columns = ext_columns[:15]

    for cols in (ext_columns, mid_columns, core_columns):
        payload = {
            "filter": [{"left": "type", "operation": "in_range", "right": ["stock"]}],
            "options": {"lang": "en"},
            "markets": ["pakistan"],
            "columns": cols,
            "sort": {"sortBy": "market_cap_basic", "sortOrder": "desc"},
            "range": [0, 300]
        }
        try:
            r = requests.post(url, json=payload, timeout=25)
            if r.status_code == 200:
                fetched_at = now_pkt_str()
                rows = r.json().get("data", [])
                print(f"TradingView PSX Scanner fetched {len(rows)} stocks ({len(cols)} cols).")
                return rows, cols, fetched_at
            print(f"TradingView query with {len(cols)} cols returned {r.status_code}, retrying fallback...")
        except Exception as e:
            print(f"TradingView query error ({len(cols)} cols): {e}")

    return [], core_columns, now_pkt_str()


def main():
    warnings = []
    prev_prices = load_previous_prices("psx_data.json")

    dps_prices, dps_fetch_time = fetch_psx_dps_prices()
    shariah_pool, active_kmi30, shariah_source, shariah_as_of = fetch_psx_shariah_lists(warnings)
    tv_rows, tv_cols, tv_fetch_time = fetch_tradingview_psx()

    tv_price_count = sum(
        1 for item in tv_rows
        if (clean_num(dict(zip(tv_cols, item["d"])).get("close")) or 0) > 0
    )
    usable_price_count = len(dps_prices) if len(dps_prices) >= 20 else tv_price_count

    if len(dps_prices) < 20 and tv_price_count >= 20:
        warnings.append(
            f"PSX Data Portal (dps.psx.com.pk) returned {len(dps_prices)} prices; used TradingView closing prices."
        )

    # Safety check: abort without overwriting psx_data.json if fetch was incomplete
    if usable_price_count < 20 or len(tv_rows) < 100:
        print(
            f"ERROR: Safety check failed — fetched {usable_price_count} usable prices (min 20) "
            f"and {len(tv_rows)} fundamentals rows (min 100). "
            f"psx_data.json was NOT overwritten.",
            file=sys.stderr,
        )
        sys.exit(1)

    stocks = []
    for item in tv_rows:
        c = dict(zip(tv_cols, item["d"]))
        sym = c.get("name")
        name = c.get("description") or sym
        if not sym:
            continue

        if sym in dps_prices:
            raw_price = dps_prices[sym]
            price_source = "PSX Data Portal (market-watch)"
            price_as_of = dps_fetch_time
        else:
            raw_price = c.get("close")
            price_source = "TradingView Pakistan Scanner"
            price_as_of = tv_fetch_time

        price = clean_num(raw_price)
        if price == 0:
            warnings.append(f"{sym}: price is zero (skipped).")
            continue
        if price is None or price < 2.0:
            continue

        if is_non_common_share(name):
            continue

        mcap = clean_num(c.get("market_cap_basic"), 0)
        if mcap is None or mcap < MIN_MARKET_CAP_PKR:
            continue

        # Only include PSX Shariah-compliant stocks
        if sym not in shariah_pool:
            continue

        # Check >20% price move vs previous psx_data.json
        prev_price = prev_prices.get(sym)
        if prev_price and prev_price > 0:
            pct_move = (price - prev_price) / prev_price * 100.0
            if abs(pct_move) > 20.0:
                warnings.append(
                    f"{sym}: price moved {pct_move:+.1f}% vs previous psx_data.json ({prev_price} -> {price})."
                )

        psx_sector = map_psx_sector(sym, c.get("sector"), c.get("industry"))
        meta = PSX_METADATA.get(sym, {})

        pe = clean_num(c.get("price_earnings_ttm"))
        pb_raw = c.get("price_book_fq") if c.get("price_book_fq") is not None else c.get("price_book_ratio")
        pb = clean_num(pb_raw)
        roe = clean_num(c.get("return_on_equity"))
        de = clean_num(c.get("debt_to_equity"))
        div_yield = clean_num(c.get("dividends_yield_current"))
        eps_growth = clean_num(c.get("earnings_per_share_diluted_yoy_growth_ttm"))
        fcf_margin = clean_num(c.get("free_cash_flow_margin_ttm"))
        net_margin = clean_num(c.get("net_margin"))
        roa = clean_num(c.get("return_on_assets"))
        eps = clean_num(c.get("earnings_per_share_basic_ttm"))
        div_per_share = clean_num(c.get("dps_common_stock_prim_issue_fy"))
        week52_low = clean_num(c.get("price_52_week_low"))
        week52_high = clean_num(c.get("price_52_week_high"))
        avg_traded_value = clean_num(c.get("Value.Traded"), 0)

        # Unclipped Cash Conversion Ratio (FCF / Net Income = FCF Margin / Net Margin)
        fcf_to_net_income = None
        if fcf_margin is not None and net_margin is not None and net_margin > 0:
            fcf_to_net_income = round(fcf_margin / net_margin, 2)

        # Qualitative macro defaults (stored ONLY inside "notes")
        default_usd = "Neutral"
        if psx_sector in ("Technology & Communication", "Textile Composite"):
            default_usd = "Strong Exporter"
        elif psx_sector == "Oil & Gas Exploration":
            default_usd = "Strong USD Linked"
        elif psx_sector in ("Pharmaceuticals", "Automobile Assembler"):
            default_usd = "Importer Risk"

        default_circ = psx_sector in ("Power Generation & Distribution", "Oil & Gas Exploration")
        default_rate = "Neutral"
        if psx_sector == "Commercial Banks":
            default_rate = "High-Rate Positive"
        elif psx_sector in ("Cement", "Textile Composite", "Automobile Assembler", "Engineering & Steel"):
            default_rate = "Low-Rate Positive"

        circ_risk = meta.get("circularDebtRisk", default_circ)
        if "ocfQuality" in meta:
            ocf_quality = meta["ocfQuality"]
        elif fcf_to_net_income is not None:
            ocf_quality = "High" if fcf_to_net_income >= 0.85 else ("Medium" if fcf_to_net_income >= 0.45 else "Low")
        elif circ_risk:
            ocf_quality = "Medium (Receivables)"
        elif fcf_margin is not None:
            ocf_quality = "High" if fcf_margin >= 8 else ("Medium" if fcf_margin >= 0 else "Low")
        else:
            ocf_quality = None

        # Flags
        flags = []
        if eps_growth is not None and (eps_growth > 300 or eps_growth < -100):
            flags.append("low_base")
        if div_yield is not None and div_yield > 12:
            flags.append("check_one_off_dividend")
        if fcf_to_net_income is not None and abs(fcf_to_net_income) > 3:
            flags.append("extreme_fcf_ratio")

        # Status & statusReason
        exclude_reasons = []
        if roe is not None and roe < 0:
            exclude_reasons.append(f"Negative ROE ({roe}%)")
        if pe is None:
            exclude_reasons.append("PE is null")

        if exclude_reasons:
            status = "exclude"
            status_reason = "; ".join(exclude_reasons)
        else:
            watch_reasons = []
            if flags:
                watch_reasons.append(f"Flags: {', '.join(flags)}")
            if fcf_to_net_income is not None and fcf_to_net_income < 0.5:
                watch_reasons.append(f"Weak cash conversion ({fcf_to_net_income})")
            if roe is not None and roe < 10:
                watch_reasons.append(f"Low ROE ({roe}%)")

            if watch_reasons:
                status = "watch"
                status_reason = "; ".join(watch_reasons)
            else:
                status = "investable"
                status_reason = "Passed ROE, PE, cash conversion, and flag checks"

        stock_entry = {
            "symbol": sym,
            "name": name,
            "sector": psx_sector,
            "price": price,
            "changePct": clean_num(c.get("change")),
            "marketCap": mcap,
            "pe": pe,
            "pb": pb,
            "roe": roe,
            "roa": roa,
            "netMargin": net_margin,
            "debtToEquity": None if psx_sector == "Commercial Banks" else de,
            "divYield": div_yield,
            "epsGrowth": eps_growth,
            "fcf_to_net_income": fcf_to_net_income,
            "eps": eps,
            "dividendPerShare": div_per_share,
            "week52Low": week52_low,
            "week52High": week52_high,
            "avgTradedValue": avg_traded_value,
            "nextExDivDate": None,
            "shariah": True,
            "kmi30": sym in active_kmi30,
            "flags": flags,
            "status": status,
            "statusReason": status_reason,
            "priceAsOf": price_as_of,
            "priceSource": price_source,
            "fundamentalsAsOf": tv_fetch_time,
            "notes": {
                "group": meta.get("group", "PSX Listed"),
                "moat": meta.get("moat", ""),
                "circularDebtRisk": circ_risk,
                "ocfQuality": ocf_quality,
                "usdHedge": meta.get("usdHedge", default_usd),
                "rateImpact": meta.get("rateImpact", default_rate),
                "div_streak_years": meta.get("div_streak_years"),
            },
        }

        if psx_sector == "Commercial Banks":
            stock_entry["npl"] = None
            stock_entry["casa"] = None
            stock_entry["car"] = None

        stocks.append(stock_entry)

    output = {
        "lastUpdated": now_pkt_str(),
        "source": "PSX Data Portal (Prices & KMI Shariah Only) + TradingView Pakistan Scanner",
        "shariahSource": shariah_source,
        "shariahAsOf": shariah_as_of,
        "schemaVersion": 3,
        "warnings": warnings,
        "stocks": stocks,
    }

    with open("psx_data.json", "w", encoding="utf-8") as f:
        json.dump(output, f, indent=2)
    print(f"Saved {len(stocks)} Shariah-compliant stocks to psx_data.json ({len(warnings)} warnings).")


if __name__ == "__main__":
    main()
