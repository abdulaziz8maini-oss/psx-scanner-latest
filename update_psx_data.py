import json
import datetime
import requests
from bs4 import BeautifulSoup

# Pakistan-specific Qualitative & Macro Metadata (enriched onto live market data)
PSX_METADATA = {
    "MEBL": {"group": "Noor Financial / Islamic", "shariah": True, "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "payoutConsistency": 95, "moat": "Strongest Islamic Retail Banking Deposit Moat"},
    "SYS": {"group": "Systems Group", "shariah": True, "circularDebtRisk": False, "usdHedge": "Strong Exporter", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 85, "moat": "Largest Pakistani IT Exporter (USD Revenue)"},
    "EFERT": {"group": "Engro Corp", "shariah": True, "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 95, "moat": "Pricing Power & Concessional Gas Advantage"},
    "FFC": {"group": "Fauji Foundation", "shariah": True, "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 96, "moat": "Urea Market Leader & High Cash Reserves"},
    "LUCK": {"group": "Yunus Brothers (YB)", "shariah": True, "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "payoutConsistency": 75, "moat": "Diversified Conglomerate (Cement, Auto, Power, Pharma)"},
    "OGDC": {"group": "Govt of Pakistan", "shariah": True, "circularDebtRisk": True, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "Medium (Receivables)", "payoutConsistency": 85, "moat": "Largest Reserves; USD-linked Wellhead Pricing"},
    "PPL": {"group": "Govt of Pakistan", "shariah": True, "circularDebtRisk": True, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "Medium (Receivables)", "payoutConsistency": 75, "moat": "Major Gas Producer; Gas Tariff Reforms"},
    "MARI": {"group": "Fauji / Govt", "shariah": True, "circularDebtRisk": False, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 90, "moat": "Lowest Finding Cost & Lower Circular Debt Exposure"},
    "HUBC": {"group": "Mega Conglomerate", "shariah": True, "circularDebtRisk": True, "usdHedge": "USD Indexed Tariff", "rateImpact": "Neutral", "ocfQuality": "Medium (Receivables)", "payoutConsistency": 80, "moat": "Largest IPP + Coal/Thar & EV Diversification"},
    "MCB": {"group": "Nishat / Mansha", "shariah": False, "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "payoutConsistency": 95, "moat": "High Current Account Mix & Consistent Dividends"},
    "UBL": {"group": "Bestway Group", "shariah": False, "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "payoutConsistency": 92, "moat": "Strong Treasury & Digital Banking"},
    "HBL": {"group": "Aga Khan Fund (AKFED)", "shariah": False, "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "High-Rate Positive", "ocfQuality": "High", "payoutConsistency": 85, "moat": "Largest Branch Network & Intl Presence"},
    "COLG": {"group": "Lakson Group", "shariah": True, "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 90, "moat": "Dominant Consumer Brands & Pricing Power"},
    "GLAXO": {"group": "Haleon / GSK Global", "shariah": True, "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 75, "moat": "Strong Pharma Brands + Deregulation Benefit"},
    "ILP": {"group": "Interloop Group", "shariah": True, "circularDebtRisk": False, "usdHedge": "Strong Exporter", "rateImpact": "Low-Rate Positive", "ocfQuality": "Medium", "payoutConsistency": 82, "moat": "Global Hosiery & Apparel Exporter"},
    "MTL": {"group": "Sikandar Mustafa", "shariah": True, "circularDebtRisk": False, "usdHedge": "Importer Risk", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "payoutConsistency": 90, "moat": "Dominant Tractor Market Share"},
    "PSO": {"group": "Govt of Pakistan", "shariah": True, "circularDebtRisk": True, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "Low (Receivables)", "payoutConsistency": 65, "moat": "Largest OMC Network; Heavily Exposed to Circular Debt"},
    "ENGRO": {"group": "Dawood / Engro", "shariah": True, "circularDebtRisk": False, "usdHedge": "Partial Hedge", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 90, "moat": "Premier Holding Company (Fertilizer, Petrochem, Energy)"},
    "POL": {"group": "Attock Group", "shariah": True, "circularDebtRisk": False, "usdHedge": "Strong USD Linked", "rateImpact": "Neutral", "ocfQuality": "High", "payoutConsistency": 92, "moat": "Clean Balance Sheet Oil Producer & High Dividend"},
    "MLCF": {"group": "Kohinoor / Saigol", "shariah": True, "circularDebtRisk": False, "usdHedge": "Neutral", "rateImpact": "Low-Rate Positive", "ocfQuality": "High", "payoutConsistency": 60, "moat": "Low-Cost North Cement Producer"},
}

def fetch_psx_dps_prices():
    """Try fetching official latest closing prices from PSX Data Portal."""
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
                        current = float(cols[7].replace(",", ""))
                        prices[sym] = current
                    except ValueError:
                        pass
        print(f"PSX DPS fetched {len(prices)} symbols.")
    except Exception as e:
        print(f"PSX DPS fallback triggered: {e}")
    return prices

def fetch_tradingview_psx():
    """Fetch prices + fundamental ratios for PSX stocks via TradingView Pakistan Scanner."""
    url = "https://scanner.tradingview.com/pakistan/scan"
    payload = {
        "filter": [{"left": "type", "operation": "in_range", "right": ["stock"]}],
        "options": {"lang": "en"},
        "markets": ["pakistan"],
        "columns": [
            "name", "description", "sector", "close", "change",
            "market_cap_basic", "price_earnings_ttm", "price_book_fq",
            "return_on_equity", "debt_to_equity", "dividends_yield_current",
            "earnings_per_share_diluted_yoy_growth_ttm"
        ],
        "sort": {"sortBy": "market_cap_basic", "sortOrder": "desc"},
        "range": [0, 150]
    }
    r = requests.post(url, json=payload, timeout=20)
    r.raise_for_status()
    rows = r.json().get("data", [])
    print(f"TradingView PSX Scanner fetched {len(rows)} stocks.")
    return rows

def main():
    dps_prices = fetch_psx_dps_prices()
    tv_rows = fetch_tradingview_psx()

    stocks = []
    for item in tv_rows:
        d = item["d"]
        sym = d[0]
        price = dps_prices.get(sym) or d[3] or 0
        if not price:
            continue

        sector = d[2] or "Other"
        meta = PSX_METADATA.get(sym, {})

        # Auto-infer basic macro tags if not in manual metadata
        usd_hedge = meta.get("usdHedge", "Strong Exporter" if "Tech" in sector else "Neutral")
        circ_risk = meta.get("circularDebtRisk", False)
        shariah = meta.get("shariah", False)

        stocks.append({
            "symbol": sym,
            "name": d[1] or sym,
            "sector": sector,
            "group": meta.get("group", "PSX Listed"),
            "price": round(float(price), 2),
            "changePct": round(float(d[4] or 0), 2),
            "marketCap": d[5] or 0,
            "pe": round(float(d[6]), 2) if d[6] is not None else 0,
            "pb": round(float(d[7]), 2) if d[7] is not None else 0,
            "roe": round(float(d[8]), 2) if d[8] is not None else 0,
            "debtToEquity": round(float(d[9]), 2) if d[9] is not None else 0,
            "divYield": round(float(d[10] or 0), 2),
            "epsGrowth": round(float(d[11] or 0), 2),
            "payoutConsistency": meta.get("payoutConsistency", 70),
            "ocfQuality": meta.get("ocfQuality", "Medium (Receivables)" if circ_risk else "Standard"),
            "circularDebtRisk": circ_risk,
            "usdHedge": usd_hedge,
            "rateImpact": meta.get("rateImpact", "High-Rate Positive" if "Bank" in sector else "Neutral"),
            "shariah": shariah,
            "moat": meta.get("moat", "")
        })

    output = {
        "lastUpdated": datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=5))).strftime("%Y-%m-%d %I:%M %p PKT"),
        "source": "PSX Data Portal + TradingView Pakistan Scanner",
        "stocks": stocks
    }

    with open("psx_data.json", "w", encoding="utf-8") as f:
        json.dump(output, f, indent=2)
    print(f"Saved {len(stocks)} stocks to psx_data.json")

if __name__ == "__main__":
    main()
