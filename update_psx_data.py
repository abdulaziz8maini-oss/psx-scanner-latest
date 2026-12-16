import json
import datetime
import requests
from bs4 import BeautifulSoup

# Minimum Market Cap: PKR 1.5 Billion (filters out tiny illiquid/penny traps)
MIN_MARKET_CAP_PKR = 1_500_000_000

FALLBACK_SHARIAH = {
    "AIRLINK", "ATRL", "CNERGY", "CPHL", "DGKC", "EFERT", "ENGROH", "FATIMA",
    "FCCL", "FFC", "FFL", "GAL", "GHNI", "GLAXO", "HCAR", "HUBC", "LUCK",
    "MARI", "MEBL", "MLCF", "MTL", "NML", "NRL", "OGDC", "PAEL", "PPL",
    "PRL", "PSO", "SAZEW", "SEARL", "SNGP", "SSGC", "SYS", "TREET",
    "ABOT", "CHCC", "PIOC", "KOHC", "COLG", "FABL", "ILP", "HINOON",
    "NATF", "UNITY", "ISL", "MUGHAL", "TGL", "AVN", "JVDC", "DCR", "APL"
}

SYMBOL_SECTOR_MAP = {
    # Commercial Banks
    "MEBL": "Commercial Banks", "MCB": "Commercial Banks", "UBL": "Commercial Banks",
    "HBL": "Commercial Banks", "BAFL": "Commercial Banks", "BAHL": "Commercial Banks",
    "ABL": "Commercial Banks", "BOP": "Commercial Banks", "FABL": "Commercial Banks",
    "AKBL": "Commercial Banks", "NBP": "Commercial Banks", "SNBL": "Commercial Banks",
    "BIPL": "Commercial Banks", "SCBPL": "Commercial Banks", "JSBL": "Commercial Banks",
    # Oil & Gas Exploration
    "OGDC": "Oil & Gas Exploration", "PPL": "Oil & Gas Exploration",
    "MARI": "Oil & Gas Exploration", "POL": "Oil & Gas Exploration",
    # Oil & Gas Marketing & Refineries
    "PSO": "Oil & Gas Marketing", "APL": "Oil & Gas Marketing",
    "WAFI": "Oil & Gas Marketing", "SNGP": "Oil & Gas Marketing", "SSGC": "Oil & Gas Marketing",
    "ATRL": "Refinery", "NRL": "Refinery", "PRL": "Refinery", "CNERGY": "Refinery",
    # Fertilizer
    "FFC": "Fertilizer", "EFERT": "Fertilizer", "FATIMA": "Fertilizer", "ENGROH": "Fertilizer",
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
    "GAL": "Automobile Assembler", "GHNI": "Automobile Assembler", "DFML": "Automobile Assembler",
    # Chemicals / FMCG / Food
    "COLG": "Chemicals / FMCG", "NESTLE": "Chemicals / FMCG", "UPFL": "Chemicals / FMCG",
    "NATF": "Chemicals / FMCG", "FFL": "Chemicals / FMCG", "UNITY": "Chemicals / FMCG",
    "TREET": "Chemicals / FMCG", "EPCL": "Chemicals / FMCG", "LOTCHEM": "Chemicals / FMCG",
    "DOL": "Chemicals / FMCG", "ICI": "Chemicals / FMCG", "LCI": "Chemicals / FMCG",
    "PKGS": "Chemicals / FMCG", "TOMCL": "Chemicals / FMCG",
    # Engineering & Steel / Glass
    "MUGHAL": "Engineering & Steel", "ISL": "Engineering & Steel",
    "ASTL": "Engineering & Steel", "INIL": "Engineering & Steel",
    "PAEL": "Engineering & Steel", "WAVES": "Engineering & Steel",
    "TGL": "Glass & Ceramics", "GHGL": "Glass & Ceramics",
}

# Qualitative & Multi-Year Curated Metadata (optional fields enrich live API data without inventing missing ratios)
PSX_METADATA = {
    "MEBL": {"group": "Noor Financial / Islamic", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 15, "casaQuality": "Very High", "nplQuality": "Very Low (<2%)", "moat": "Strongest Islamic Retail Banking Deposit Moat"},
    "FABL": {"group": "Faysal / Ithmaar", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 7, "casaQuality": "High", "nplQuality": "Low", "moat": "Full-Fledged Converted Islamic Bank"},
    "MCB": {"group": "Nishat / Mansha", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 18, "casaQuality": "Very High", "nplQuality": "Low", "moat": "High Current Account Mix & Consistent Dividends"},
    "UBL": {"group": "Bestway Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 15, "casaQuality": "High", "nplQuality": "Low", "moat": "Strong Treasury & Digital Banking"},
    "HBL": {"group": "Aga Khan Fund (AKFED)", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 14, "casaQuality": "High", "nplQuality": "Moderate", "moat": "Largest Branch Network & Intl Presence"},
    "BAFL": {"group": "Abu Dhabi Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 12, "casaQuality": "High", "nplQuality": "Low", "moat": "Strong Retail & Consumer Financing Franchise"},
    "BAHL": {"group": "Habib Group", "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "div_streak_years": 16, "casaQuality": "High", "nplQuality": "Very Low", "moat": "Strong Trade Finance & Low NPLs"},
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

def clean_num(val, decimals=2):
    """Keep missing values as None instead of coercing to 0."""
    if val is None:
        return None
    try:
        num = float(val)
        if num != num:  # NaN check
            return None
        return round(num, decimals)
    except (TypeError, ValueError):
        return None

def is_non_common_share(name):
    n = (name or "").lower()
    blocked_terms = ("rights", "letter of right", "preference", "pref.", "warrant")
    return any(term in n for term in blocked_terms)

def fetch_psx_dps_prices():
    prices = {}
    try:
        headers = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}
        r = requests.get("https://dps.psx.com.pk/market-watch", headers=headers, timeout=15)
        if r.status_code == 200:
            soup = BeautifulSoup(r.text, "html.parser")
            for row in soup.select("table tbody tr"):
                cols = [c.get_text(strip=True) for c in row.find_all("td")]
                if len(cols) >= 8:
                    sym = cols[0].strip()
                    try:
                        prices[sym] = float(cols[7].replace(",", ""))
                    except ValueError:
                        pass
        print(f"PSX DPS Market Watch fetched {len(prices)} symbols.")
    except Exception as e:
        print(f"PSX DPS price fallback triggered: {e}")
    return prices

def fetch_psx_shariah_lists():
    kmi30 = set()
    kmi_all = set()
    headers = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}
    for idx_code, target_set in [("KMI30", kmi30), ("KMIALLSHR", kmi_all)]:
        try:
            r = requests.get(f"https://dps.psx.com.pk/indices/{idx_code}", headers=headers, timeout=15)
            if r.status_code == 200:
                soup = BeautifulSoup(r.text, "html.parser")
                for row in soup.select("table tbody tr"):
                    cols = [c.get_text(strip=True) for c in row.find_all("td")]
                    if cols and cols[0]:
                        target_set.add(cols[0].strip())
            print(f"PSX {idx_code} fetched {len(target_set)} constituents.")
        except Exception as e:
            print(f"PSX {idx_code} fetch warning: {e}")

    shariah_pool = kmi30 | kmi_all
    if len(shariah_pool) < 20:
        shariah_pool = FALLBACK_SHARIAH
    return shariah_pool, kmi30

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
    if "food" in ind or "household" in ind or "personal" in ind or "chemical" in ind or "consumer" in sec:
        return "Chemicals / FMCG"
    return tv_sector or "Other"

def fetch_tradingview_psx():
    url = "https://scanner.tradingview.com/pakistan/scan"
    ext_columns = [
        "name", "description", "sector", "industry", "close", "change",
        "market_cap_basic", "price_earnings_ttm", "price_book_fq",
        "price_book_ratio", "return_on_equity", "debt_to_equity",
        "dividends_yield_current", "earnings_per_share_diluted_yoy_growth_ttm",
        "free_cash_flow_margin_ttm", "net_margin", "return_on_assets"
    ]
    core_columns = ext_columns[:15]

    for cols in (ext_columns, core_columns):
        payload = {
            "filter": [{"left": "type", "operation": "in_range", "right": ["stock"]}],
            "options": {"lang": "en"},
            "markets": ["pakistan"],
            "columns": cols,
            "sort": {"sortBy": "market_cap_basic", "sortOrder": "desc"},
            "range": [0, 300]
        }
        r = requests.post(url, json=payload, timeout=25)
        if r.status_code == 200:
            rows = r.json().get("data", [])
            print(f"TradingView PSX Scanner fetched {len(rows)} stocks ({len(cols)} cols).")
            return rows, len(cols)
        print(f"TradingView query with {len(cols)} cols returned {r.status_code}, retrying fallback...")

    r.raise_for_status()

def main():
    dps_prices = fetch_psx_dps_prices()
    shariah_pool, kmi30_set = fetch_psx_shariah_lists()
    tv_rows, col_count = fetch_tradingview_psx()

    stocks = []
    for item in tv_rows:
        d = item["d"]
        sym = d[0]
        name = d[1] or sym
        price = dps_prices.get(sym) or d[4] or 0
        mcap = d[6] or 0

        if not price or price < 2.0:
            continue
        if is_non_common_share(name):
            continue
        if mcap < MIN_MARKET_CAP_PKR:
            continue
        # Only include official PSX Shariah-compliant (KMI) stocks
        if sym not in shariah_pool:
            continue

        psx_sector = map_psx_sector(sym, d[2], d[3])
        meta = PSX_METADATA.get(sym, {})

        pe = clean_num(d[7])
        pb = clean_num(d[8] if d[8] is not None else d[9])
        roe = clean_num(d[10])
        de = clean_num(d[11])
        div_yield = clean_num(d[12])
        eps_growth = clean_num(d[13])
        fcf_margin = clean_num(d[14])
        net_margin = clean_num(d[15]) if col_count > 15 else None
        roa = clean_num(d[16]) if col_count > 16 else None

        # Calculate Cash Conversion Ratio (FCF / Net Income = FCF Margin / Net Margin)
        fcf_to_net_income = None
        if fcf_margin is not None and net_margin is not None and net_margin > 0.5:
            fcf_to_net_income = round(max(-3.0, min(3.0, fcf_margin / net_margin)), 2)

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

        group_label = meta.get("group", "PSX Listed")
        if sym in kmi30_set and "KMI-30" not in group_label:
            group_label = f"{group_label} • KMI-30"

        stocks.append({
            "symbol": sym,
            "name": name,
            "sector": psx_sector,
            "group": group_label,
            "price": round(float(price), 2),
            "changePct": clean_num(d[5]) or 0.0,
            "marketCap": mcap,
            "pe": pe,
            "pb": pb,
            "roe": roe,
            "roa": roa,
            "netMargin": net_margin,
            "debtToEquity": de,
            "divYield": div_yield,
            "epsGrowth": eps_growth,
            "eps_cagr_3y": meta.get("eps_cagr_3y"),
            "eps_cagr_5y": meta.get("eps_cagr_5y"),
            "div_streak_years": meta.get("div_streak_years"),
            "fcf_to_net_income": fcf_to_net_income,
            "ocfQuality": ocf_quality,
            "circularDebtRisk": circ_risk,
            "usdHedge": meta.get("usdHedge", default_usd),
            "rateImpact": meta.get("rateImpact", default_rate),
            "casaQuality": meta.get("casaQuality"),
            "nplQuality": meta.get("nplQuality"),
            "shariah": True,
            "moat": meta.get("moat", "")
        })

    output = {
        "lastUpdated": datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=5))).strftime("%Y-%m-%d %I:%M %p PKT"),
        "source": "PSX Data Portal (Prices & KMI Shariah Only) + TradingView Pakistan Scanner",
        "schemaVersion": 2,
        "stocks": stocks
    }

    with open("psx_data.json", "w", encoding="utf-8") as f:
        json.dump(output, f, indent=2)
    print(f"Saved {len(stocks)} Shariah-compliant investable stocks to psx_data.json")

if __name__ == "__main__":
    main()
