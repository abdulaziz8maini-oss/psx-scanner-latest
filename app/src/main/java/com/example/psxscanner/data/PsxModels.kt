package com.example.psxscanner.data

enum class AppTab(val label: String) {
    SCREENER("Screener"),
    SECTORS("Sectors"),
    SIP("SIP Planner")
}

enum class SureVerdict(val label: String, val shortLabel: String, val rank: Int) {
    STRONG("Strong Pick", "STRONG", 0),
    WATCH("Watch", "WATCH", 1),
    AVOID("Avoid", "AVOID", 2)
}

enum class VerdictFilter(val label: String) {
    ALL("All"),
    STRONG("Strong"),
    WATCH("Watch"),
    AVOID("Avoid")
}

enum class StatusFilter(val key: String, val label: String) {
    ALL("ALL", "All Statuses"),
    INVESTABLE("investable", "Passes basic screen Only"),
    INV_WATCH("inv_watch", "Passes screen & Watch"),
    WATCH("watch", "Watch Only"),
    EXCLUDE("exclude", "Excluded Only")
}

enum class LiquidityFilter(val key: String, val label: String, val minTradedPkr: Double) {
    ANY("any", "Any Liquidity", 0.0),
    MIN_1CR("1cr", "≥ PKR 1 Cr", 10_000_000.0),
    MIN_5CR("5cr", "≥ PKR 5 Cr", 50_000_000.0),
    MIN_10CR("10cr", "≥ PKR 10 Cr", 100_000_000.0)
}

enum class StrategyPreset(
    val key: String,
    val label: String,
    val weights: ScoreWeights
) {
    COMPOUNDER("compounder", "Quality Compounder", ScoreWeights(15, 40, 20, 10, 15)),
    BALANCED("balanced", "Balanced Long-Term", ScoreWeights(20, 25, 15, 20, 20)),
    DIVIDEND("dividend", "Dividend Income", ScoreWeights(20, 15, 15, 40, 10)),
    GROWTH("growth", "High Growth & ROE", ScoreWeights(15, 40, 15, 5, 25)),
    SAFETY("safety", "Ultra-Safe Low Debt", ScoreWeights(20, 20, 35, 15, 10))
}

enum class SortKey(val label: String, val defaultAsc: Boolean) {
    VERDICT("Sure Rank", true),
    SCORE("Score", false),
    SYMBOL("Stock", true),
    SECTOR("Sector", true),
    PRICE("Price", false),
    LIQUIDITY("Liquidity", false),
    PE("P/E", true),
    PB("P/B", false),
    ROE("ROE %", false),
    EPS_GROWTH("EPS Gr %", false),
    DEBT_TO_EQUITY("Debt/Eq", true),
    DIV_YIELD("Div Yield", false),
    POS_52W("52W Pos %", false)
}

data class ScoreWeights(
    val valuation: Int = 15,
    val profitability: Int = 40,
    val debt: Int = 20,
    val dividend: Int = 10,
    val macro: Int = 15
)

data class StockNotes(
    val group: String = "PSX Listed",
    val moat: String = "",
    val circularDebtRisk: Boolean = false,
    val ocfQuality: String? = null,
    val usdHedge: String = "Neutral",
    val rateImpact: String = "Neutral"
)

data class RawStock(
    val symbol: String,
    val name: String,
    val sector: String,
    val price: Double? = null,
    val changePct: Double? = null,
    val marketCap: Double? = null,
    val pe: Double? = null,
    val pb: Double? = null,
    val roe: Double? = null,
    val roa: Double? = null,
    val netMargin: Double? = null,
    val debtToEquity: Double? = null,
    val divYield: Double? = null,
    val epsGrowth: Double? = null,
    val epsCagr5y: Double? = null,
    val epsCagr3y: Double? = null,
    val fcfToNetIncome: Double? = null,
    val eps: Double? = null,
    val dividendPerShare: Double? = null,
    val week52Low: Double? = null,
    val week52High: Double? = null,
    val tradedValueToday: Double? = null,
    val nextExDivDate: String? = null,
    val shariah: Boolean = true,
    val kmi30: Boolean = false,
    val flags: List<String> = emptyList(),
    val status: String = "investable",
    val statusReason: String = "",
    val priceAsOf: String? = null,
    val priceSource: String? = null,
    val fundamentalsAsOf: String? = null,
    val shariahSource: String? = null,
    val shariahAsOf: String? = null,
    val npl: Double? = null,
    val casa: Double? = null,
    val car: Double? = null,
    val notes: StockNotes = StockNotes()
) {
    val isBank: Boolean
        get() = sector.lowercase().contains("bank")
}

data class PillarScores(
    val valScore: Int?,
    val profScore: Int?,
    val debtScore: Int?,
    val divScore: Int?,
    val macroScore: Int?
)

data class SureCheck(
    val title: String,
    val passed: Boolean,
    val detail: String
)

data class ScoredStock(
    val raw: RawStock,
    val effectiveGrowth: Double?,
    val pos52w: Double?,
    val score: Int,
    val verdict: SureVerdict,
    val checks: List<SureCheck>,
    val checksPassed: Int,
    val verdictReason: String,
    val riskNotes: List<String>,
    val pillars: PillarScores,
    val strengths: List<String>,
    val detailRisks: List<String>
) {
    val symbol: String get() = raw.symbol
    val isBank: Boolean get() = raw.isBank
}

data class SectorMacroInfo(
    val rate: String,
    val usd: String,
    val risk: String,
    val desc: String
)

data class SectorSummary(
    val sector: String,
    val count: Int,
    val avgScore: Int,
    val topPickSymbol: String,
    val topPickScore: Int,
    val avgDivYield: Double?,
    val avgPe: Double?,
    val macro: SectorMacroInfo
)

data class PsxDataset(
    val stocks: List<RawStock>,
    val lastUpdated: String,
    val shariahSource: String,
    val shariahAsOf: String,
    val warnings: List<String>,
    val statusBadgeLabel: String,
    val isDemo: Boolean = false
)

data class FilterState(
    val query: String = "",
    val verdict: VerdictFilter = VerdictFilter.ALL,
    val sector: String = "ALL",
    val status: StatusFilter = StatusFilter.ALL,
    val liquidity: LiquidityFilter = LiquidityFilter.ANY,
    val usdOnly: Boolean = false,
    val lowDebtOnly: Boolean = false,
    val highDivOnly: Boolean = false,
    val noCircDebtOnly: Boolean = false,
    val investableOnly: Boolean = false
)

data class SipInput(
    val monthlyText: String = "25000",
    val yearsText: String = "7",
    val growthText: String = "8",
    val divText: String = "5"
)

data class SipResult(
    val totalInvested: Double,
    val futureValue: Double,
    val profitAndDividends: Double,
    val annualPassiveDiv: Double
)

object PsxReferenceData {
    val CYCLICAL_SECTORS: Set<String> = setOf(
        "Refinery",
        "Automobile Assembler",
        "Sugar",
        "Engineering & Steel"
    )

    val DEFAULT_SECTOR_INFO = SectorMacroInfo(
        rate = "Mixed",
        usd = "Mixed",
        risk = "Sector Cycle",
        desc = "Evaluate individual company fundamentals."
    )

    val SECTOR_MACRO_INFO: Map<String, SectorMacroInfo> = mapOf(
        "Commercial Banks" to SectorMacroInfo(
            rate = "High Rate = Benefit",
            usd = "Neutral",
            risk = "Tax, ADR & Policy Rate Cuts",
            desc = "Islamic banking evaluated via P/B, ROE, ROA, and asset quality (not industrial Debt/Equity)."
        ),
        "Fertilizer" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Partial Hedge",
            risk = "Gas Supply & Subsidy Policy",
            desc = "High pricing power, steady demand, and strong dividend consistency on PSX."
        ),
        "Holding" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Partial Hedge",
            risk = "HoldCo Discount & Subsidiary Dividends",
            desc = "Diversified holding companies (e.g., ENGROH) with exposure across multiple sectors."
        ),
        "Technology & Communication" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Strong USD Beneficiary",
            risk = "Global IT Slowdown / Wage Inflation",
            desc = "Best long-term PKR devaluation hedge with scalable USD revenue."
        ),
        "Oil & Gas Exploration" to SectorMacroInfo(
            rate = "Neutral",
            usd = "USD-Linked Revenues",
            risk = "Circular Debt & Gas Receivables",
            desc = "Cheap multiples and USD-pegged earnings, monitor Cash Conversion closely."
        ),
        "Oil & Gas Marketing" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Partial Hedge",
            risk = "Inventory Losses & Circular Debt",
            desc = "Margin-controlled sector; debt-free OMCs outperform leveraged peers."
        ),
        "Refinery" to SectorMacroInfo(
            rate = "Neutral",
            usd = "USD Crack Spreads",
            risk = "Refinery Policy & Volatile Margins",
            desc = "Cyclical margins tied to global diesel/petrol spreads and upgrade policy."
        ),
        "Transportation" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Freight & Trade Linked",
            risk = "Fuel Costs & Trade Slowdown",
            desc = "Shipping, air, and freight operators sensitive to fuel prices and cargo volumes."
        ),
        "Transport & Logistics" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Trade Volume Linked",
            risk = "Import/Export Slowdown",
            desc = "Bulk terminal and port logistics businesses tied to Pakistan trade volumes."
        ),
        "Cement" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "Coal Import Cost",
            risk = "Energy Costs & Construction Slowdown",
            desc = "Cyclical compounders that benefit strongly when KIBOR falls."
        ),
        "Power Generation & Distribution" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Tariff Indexed",
            risk = "IPP Contract Renegotiations & Circular Debt",
            desc = "High dividend yields but heavily tied to government policy and receivables."
        ),
        "Pharmaceuticals" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Raw Material Import Cost",
            risk = "PKR Devaluation & DRAP Pricing",
            desc = "Defensive healthcare demand; deregulation supports margin recovery."
        ),
        "Health Services" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Imported Equipment Cost",
            risk = "Medical Inflation & Capex",
            desc = "Hospital and diagnostic chains benefiting from long-term healthcare demand."
        ),
        "Textile Composite" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "Strong Exporter",
            risk = "Energy Tariffs & Cotton Crop",
            desc = "Export-driven earnings, sensitive to gas/electricity tariffs and KIBOR."
        ),
        "Automobile Assembler" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "High Import Dependency",
            risk = "Auto Financing Rates & PKR Drop",
            desc = "Boom-bust cycle linked directly to interest rates and FX stability."
        ),
        "Sugar" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "Export Quota Policy",
            risk = "Sugarcane Cost & Govt Export Bans",
            desc = "Seasonal agro-industrial plays; watch working capital debt and ethanol exports."
        ),
        "Food" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Mixed / Dairy & Grain",
            risk = "Inflation & Raw Milk/Packaging Costs",
            desc = "Strong consumer staple brands with steady household demand."
        ),
        "Chemicals" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Mixed / Petrochem Margins",
            risk = "Global PVC/PTA Spreads & Gas Costs",
            desc = "Includes industrial chemicals and consumer household/personal care leaders."
        ),
        "Process Industries" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "Mixed Raw Material Imports",
            risk = "Energy Tariffs & Commodity Cycles",
            desc = "Industrial processing, paper/packaging, and chemical/agri-input manufacturers."
        ),
        "Commercial Services" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Domestic B2B Linked",
            risk = "Corporate Spending & Labor Costs",
            desc = "B2B, media, security, and corporate service providers."
        ),
        "Distribution Services" to SectorMacroInfo(
            rate = "Neutral",
            usd = "Import/Wholesale Linked",
            risk = "Working Capital & FX Pass-Through",
            desc = "Wholesale and retail distribution networks dependent on inventory turnover."
        ),
        "Insurance & Financial Services" to SectorMacroInfo(
            rate = "Mixed / Investment Income",
            usd = "Neutral",
            risk = "Claims Ratio & Equity Market Cycles",
            desc = "Takaful, modaraba, and financial service firms sensitive to policy rates and markets."
        ),
        "Engineering & Steel" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "Steel Scrap / Coil Imports",
            risk = "Construction Demand & High Debt",
            desc = "Highly sensitive to interest rates and infrastructure spending."
        ),
        "Real Estate" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "PKR Asset Hedge",
            risk = "Taxation & Project Execution",
            desc = "Land-bank and REIT/development plays that act as long-term inflation hedges."
        ),
        "Glass & Ceramics" to SectorMacroInfo(
            rate = "Low Rate = Benefit",
            usd = "Import Substitution",
            risk = "Gas Tariffs & Construction Cycle",
            desc = "Industrial glass/tile manufacturers tied to housing and auto demand."
        )
    )

    val BASELINE_STOCKS: List<RawStock> = listOf(
        RawStock(
            symbol = "MARI",
            name = "Mari Energies Limited (Demo Placeholder)",
            sector = "Oil & Gas Exploration",
            shariah = true,
            kmi30 = true,
            status = "watch",
            statusReason = "Demo placeholder — load psx_data.json",
            notes = StockNotes(group = "Demo")
        ),
        RawStock(
            symbol = "MEBL",
            name = "Meezan Bank Limited (Demo Placeholder)",
            sector = "Commercial Banks",
            shariah = true,
            kmi30 = true,
            status = "watch",
            statusReason = "Demo placeholder — load psx_data.json",
            notes = StockNotes(group = "Demo")
        )
    )
}
