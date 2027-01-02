package com.example.psxscanner.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object StockScorer {

    private fun clamp(value: Int, minVal: Int, maxVal: Int): Int = max(minVal, min(maxVal, value))

    private fun weightedValidAvg(items: List<Pair<Double?, Double>>): Int? {
        var sum = 0.0
        var wTotal = 0.0
        for ((value, weight) in items) {
            if (value != null && weight > 0.0 && value.isFinite()) {
                sum += value * weight
                wTotal += weight
            }
        }
        return if (wTotal > 0.0) (sum / wTotal).roundToInt() else null
    }

    fun scoreStock(s: RawStock, weights: ScoreWeights): ScoredStock {
        val isBank = s.isBank
        val flags = s.flags

        // 1. Valuation Score (null-safe, with cyclical peak-cycle guardrail)
        val isCyclicalLowPe = s.sector in PsxReferenceData.CYCLICAL_SECTORS &&
            s.pe != null && s.pe > 0.0 && s.pe < 4.5
        val pePts: Double? = s.pe?.let { pe ->
            val rawPts = when {
                pe <= 0.0 -> 15.0
                pe <= 5.0 -> 95.0
                pe <= 8.0 -> 82.0
                pe <= 12.0 -> 68.0
                pe <= 18.0 -> 50.0
                else -> 30.0
            }
            if (isCyclicalLowPe) min(rawPts, 60.0) else rawPts
        }

        val pbPts: Double? = s.pb?.takeIf { it > 0.0 }?.let { pb ->
            if (isBank) {
                when {
                    pb <= 0.8 -> 95.0
                    pb <= 1.2 -> 82.0
                    pb <= 1.8 -> 68.0
                    pb <= 2.6 -> 52.0
                    else -> 40.0
                }
            } else {
                when {
                    pb <= 0.8 -> 92.0
                    pb <= 1.5 -> 80.0
                    pb <= 2.5 -> 65.0
                    pb <= 4.0 -> 48.0
                    else -> 32.0
                }
            }
        }

        val valScore: Int? = if (isBank) {
            weightedValidAvg(listOf(pePts to 0.35, pbPts to 0.65))
        } else {
            weightedValidAvg(listOf(pePts to 0.70, pbPts to 0.30))
        }

        // 2. Profitability, Growth & Cash Conversion (cashPts strictly null for Banks)
        val roePts: Double? = s.roe?.let { roe ->
            when {
                roe >= 30.0 -> 95.0
                roe >= 20.0 -> 82.0
                roe >= 15.0 -> 68.0
                roe >= 10.0 -> 48.0
                roe >= 0.0 -> 25.0
                else -> 10.0
            }
        }

        val multiGrowth = s.epsCagr5y ?: s.epsCagr3y
        val effectiveGrowth = multiGrowth ?: s.epsGrowth

        val epsPts: Double? = effectiveGrowth?.let { eg ->
            val isOneYearOnly = multiGrowth == null
            val cashStrong = !isBank && s.fcfToNetIncome != null &&
                s.fcfToNetIncome >= 0.8 && s.fcfToNetIncome <= 3.0
            if (flags.contains("low_base")) {
                if (eg > 0.0) 55.0 else 20.0
            } else {
                val g = if (isOneYearOnly && !cashStrong && eg > 35.0) 25.0 else eg
                when {
                    g >= 20.0 -> 92.0
                    g >= 12.0 -> 78.0
                    g >= 5.0 -> 62.0
                    g >= 0.0 -> 45.0
                    else -> 18.0
                }
            }
        }

        val cashPts: Double? = if (!isBank) {
            val fcf = s.fcfToNetIncome
            val ocf = s.notes.ocfQuality
            when {
                fcf != null -> {
                    if (flags.contains("extreme_fcf_ratio") || abs(fcf) > 3.0) {
                        if (fcf > 0.0) 50.0 else 20.0
                    } else {
                        when {
                            fcf >= 1.0 -> 96.0
                            fcf >= 0.8 -> 85.0
                            fcf >= 0.55 -> 62.0
                            fcf >= 0.25 -> 40.0
                            else -> 20.0
                        }
                    }
                }
                !ocf.isNullOrBlank() -> {
                    when {
                        ocf == "High" -> 90.0
                        ocf.contains("Medium") -> 58.0
                        ocf == "Low" -> 30.0
                        else -> 65.0
                    }
                }
                else -> null
            }
        } else {
            null
        }

        val profScore: Int? = weightedValidAvg(listOf(roePts to 0.40, epsPts to 0.30, cashPts to 0.30))

        // 3. Safety Score (Banks: ROA/NPL/CASA/CAR; Non-Banks: Debt/Equity)
        val debtScore: Int? = if (isBank) {
            val roaPts = s.roa?.let { roa ->
                when {
                    roa >= 2.0 -> 95.0
                    roa >= 1.4 -> 84.0
                    roa >= 0.9 -> 68.0
                    roa >= 0.4 -> 48.0
                    else -> 25.0
                }
            }
            val nplPts = s.npl?.let { npl -> if (npl <= 2.5) 95.0 else if (npl <= 5.0) 80.0 else 55.0 }
            val casaPts = s.casa?.let { casa -> if (casa >= 75.0) 95.0 else if (casa >= 60.0) 80.0 else 60.0 }
            val carPts = s.car?.let { car -> if (car >= 16.0) 95.0 else if (car >= 12.5) 80.0 else 55.0 }
            weightedValidAvg(listOf(roaPts to 0.55, nplPts to 0.15, casaPts to 0.15, carPts to 0.15))
        } else {
            s.debtToEquity?.let { de ->
                when {
                    de == 0.0 -> 98
                    de <= 0.25 -> 90
                    de <= 0.5 -> 76
                    de <= 0.85 -> 55
                    de <= 1.3 -> 35
                    else -> 15
                }
            }
        }

        // 4. Dividend Score
        val divScore: Int? = s.divYield?.let { dy ->
            if (flags.contains("check_one_off_dividend")) {
                78
            } else {
                when {
                    dy >= 11.0 -> 96
                    dy >= 8.0 -> 85
                    dy >= 5.0 -> 68
                    dy >= 2.0 -> 48
                    dy > 0.0 -> 30
                    else -> 20
                }
            }
        }

        // 5. Macro & FX Fit Score
        var rawMacro = 65
        val usdHedge = s.notes.usdHedge
        when {
            usdHedge.contains("Strong") -> rawMacro += 18
            usdHedge.contains("Partial") || usdHedge.contains("Indexed") -> rawMacro += 8
            usdHedge.contains("Importer") -> rawMacro -= 8
        }
        val macroScore = clamp(rawMacro, 20, 100)

        var total = (weightedValidAvg(
            listOf(
                valScore?.toDouble() to weights.valuation.toDouble(),
                profScore?.toDouble() to weights.profitability.toDouble(),
                debtScore?.toDouble() to weights.debt.toDouble(),
                divScore?.toDouble() to weights.dividend.toDouble(),
                macroScore.toDouble() to weights.macro.toDouble()
            )
        ) ?: 50).toDouble()

        // 6. Direct Risk & Flag Penalties
        val riskNotes = mutableListOf<String>()
        if (s.notes.circularDebtRisk) {
            val ocf = s.notes.ocfQuality ?: ""
            val weakCash = (!isBank && s.fcfToNetIncome != null && s.fcfToNetIncome < 0.65) ||
                ocf.contains("Medium") || ocf.contains("Low")
            if (weakCash) {
                total -= 12.0
                total = min(total, 76.0)
                riskNotes.add("Circular Debt + Weak Cash Conversion (-12 pts, max cap 76)")
            } else {
                total -= 6.0
                total = min(total, 84.0)
                riskNotes.add("Circular Debt Policy Exposure (-6 pts, max cap 84)")
            }
        }

        if (usdHedge.contains("Importer")) {
            val nm = s.netMargin
            if (nm != null && nm >= 12.0) {
                total -= 3.0
                riskNotes.add("Import FX Risk cushioned by ${fmt(nm, 1)}% Net Margin (-3 pts)")
            } else {
                total -= 8.0
                riskNotes.add("Import Cost & PKR Depreciation Margin Risk (-8 pts)")
            }
        }

        if (s.status == "exclude") {
            total = min(total, 45.0)
            riskNotes.add("Status Excluded: ${s.statusReason.ifBlank { "Failed screening criteria" }}")
        }

        val isCyclical = s.sector in PsxReferenceData.CYCLICAL_SECTORS
        if (isCyclicalLowPe) {
            total = min(total, 58.0)
            riskNotes.add("Peak-cycle low P/E trap guardrail (max cap 58)")
        } else if (isCyclical && effectiveGrowth == null) {
            total = min(total, 62.0)
            riskNotes.add("Cyclical sector with missing EPS growth (max cap 62)")
        }
        if (flags.contains("low_base") && (s.divYield == null || s.divYield <= 0.0)) {
            total = min(total - 8.0, 60.0)
            riskNotes.add("Low-base EPS jump with no dividend (max cap 60)")
        }

        val finalScore = clamp(total.roundToInt(), 5, 100)

        // 52W Position % (display only)
        val pos52w: Double? = if (
            s.price != null && s.week52Low != null && s.week52High != null &&
            s.week52High > s.week52Low
        ) {
            ((s.price - s.week52Low) / (s.week52High - s.week52Low)) * 100.0
        } else {
            null
        }

        // Strengths & detail risks (exact rules from index.html openModal)
        val strengths = mutableListOf<String>()
        if (s.pe != null && s.pe > 0.0 && s.pe <= 7.0) {
            strengths.add("Attractive Valuation: Low P/E of ${fmt(s.pe, 1)}x.")
        }
        if (s.roe != null && s.roe >= 20.0) {
            strengths.add("High Capital Efficiency: Strong ROE of ${fmt(s.roe, 1)}%.")
        }
        if (s.divYield != null && s.divYield >= 7.0 && !flags.contains("check_one_off_dividend")) {
            strengths.add("Strong Passive Income: Dividend Yield of ${fmt(s.divYield, 1)}%.")
        }
        if (!isBank && s.fcfToNetIncome != null && s.fcfToNetIncome >= 0.85 && s.fcfToNetIncome <= 3.0) {
            strengths.add("Real Cash Earnings: FCF/Net Profit conversion of ${fmt(s.fcfToNetIncome, 2)}x.")
        }
        if (!isBank && s.debtToEquity != null && s.debtToEquity <= 0.25) {
            strengths.add("Low Leverage: Debt/Equity of ${fmt(s.debtToEquity, 2)}.")
        }
        if (usdHedge.contains("Strong")) {
            strengths.add("PKR Depreciation Hedge: Revenue linked to USD.")
        }
        if (s.notes.moat.isNotBlank()) {
            strengths.add("Competitive Moat: ${s.notes.moat}.")
        }
        if (strengths.isEmpty()) {
            strengths.add("Review latest annual report on PSX Data Portal.")
        }

        val detailRisks = riskNotes.toMutableList()
        if (isCyclicalLowPe && s.pe != null) {
            detailRisks.add("Cyclical Low P/E Guardrail: Ultra-low P/E (${fmt(s.pe, 1)}x) in ${s.sector} capped to avoid peak-cycle trap.")
        }
        if (!isBank && s.debtToEquity != null && s.debtToEquity > 0.7) {
            detailRisks.add("High Leverage (D/E ${fmt(s.debtToEquity, 2)}): Sensitive to KIBOR rates.")
        }
        if (s.pe != null && s.pe > 15.0) {
            detailRisks.add("Growth Priced In: P/E of ${fmt(s.pe, 1)}x requires consistent future earnings.")
        }
        if (s.pe != null && s.pe <= 0.0) {
            detailRisks.add("Negative/Zero Earnings: Profitability under pressure.")
        }
        if (flags.contains("low_base")) {
            detailRisks.add("Low-Base EPS Distortion (${fmt(s.epsGrowth, 1, "%")}): Do not extrapolate 1-year jump.")
        }
        if (flags.contains("check_one_off_dividend")) {
            detailRisks.add("High Dividend Alert (${fmt(s.divYield, 1, "%")}): Verify if payout includes a one-off special dividend.")
        }
        if (flags.contains("extreme_fcf_ratio")) {
            detailRisks.add("Extreme Cash Ratio (${fmt(s.fcfToNetIncome, 2, "x")}): Working capital or one-off cash flow distortion.")
        }
        if (detailRisks.isEmpty()) {
            detailRisks.add("Standard market volatility & macro/tax policy shifts in Pakistan.")
        }

        // 7. Exact 6-Point Sure Verification Checklist
        val liqPkr = s.tradedValueToday ?: 0.0
        val liqCompact = if (s.tradedValueToday != null) StockScorer.fmtCompact(s.tradedValueToday).removePrefix("PKR ") else "N/A"
        val pe = s.pe
        val roe = s.roe
        val de = s.debtToEquity
        val roa = s.roa
        val dy = s.divYield

        val passCoreScreen = s.status == "investable"
        val passProfitPrice = pe != null && pe > 0.0 && pe <= 18.0 && roe != null && roe >= 15.0
        val passSafeBalance = if (isBank) (roa != null && roa >= 1.2) else (de != null && de <= 0.60)
        val passLiquidity = liqPkr >= 50_000_000.0
        val passStableSector = !isCyclical
        val passCleanData = flags.isEmpty() && !s.notes.circularDebtRisk &&
            dy != null && dy > 0.0 &&
            effectiveGrowth != null && effectiveGrowth >= 0.0

        val checks = listOf(
            SureCheck(
                title = "Core Screen",
                passed = passCoreScreen,
                detail = if (passCoreScreen) "Passes basic screen" else s.statusReason.ifBlank { s.status.replaceFirstChar { it.uppercase() } }
            ),
            SureCheck(
                title = "Profit & Price",
                passed = passProfitPrice,
                detail = "P/E ${fmt(pe, 1, "x")} • ROE ${fmt(roe, 1, "%")} (need P/E 0–18, ROE ≥ 15%)"
            ),
            SureCheck(
                title = "Safe Balance Sheet",
                passed = passSafeBalance,
                detail = if (isBank) {
                    "Bank ROA ${fmt(roa, 2, "%")} (need ≥ 1.2%)"
                } else {
                    "Debt/Eq ${fmt(de, 2)} (need ≤ 0.60)"
                }
            ),
            SureCheck(
                title = "High Liquidity",
                passed = passLiquidity,
                detail = "$liqCompact/day (ideal ≥ 5 Cr)"
            ),
            SureCheck(
                title = "Stable Business",
                passed = passStableSector,
                detail = if (passStableSector) "${s.sector}" else "${s.sector} (cyclical swings)"
            ),
            SureCheck(
                title = "Clean Data & Payout",
                passed = passCleanData,
                detail = buildList {
                    if (flags.isNotEmpty()) add("Flag: ${flags.joinToString()}")
                    if (s.notes.circularDebtRisk) add("Circular debt")
                    if (dy == null || dy <= 0.0) add("No dividend")
                    if (effectiveGrowth == null) add("Missing EPS gr")
                    else if (effectiveGrowth < 0.0) add("EPS ${fmt(effectiveGrowth, 1, "%")}")
                }.ifEmpty { listOf("No flags • Div ${fmt(dy, 1, "%")} • EPS ${fmt(effectiveGrowth, 1, "%")}") }.joinToString(" • ")
            )
        )
        val checksPassed = checks.count { it.passed }

        val verdict = when {
            passCoreScreen && passProfitPrice && (pe ?: 99.0) <= 15.0 && passSafeBalance &&
                passStableSector && passCleanData && liqPkr >= 10_000_000.0 -> SureVerdict.STRONG
            s.status == "exclude"
                || pe == null || pe <= 0.0 || pe > 25.0
                || roe == null || roe < 10.0
                || (isCyclical && (pe < 4.0 || effectiveGrowth == null))
                || (!isBank && de != null && de > 1.2 && (s.notes.circularDebtRisk || flags.isNotEmpty()))
                || (flags.isNotEmpty() && (s.status == "watch" || (dy ?: 0.0) <= 0.0))
                || (liqPkr < 10_000_000.0 && ((dy ?: 0.0) <= 0.0 || s.status == "watch")) -> SureVerdict.AVOID
            else -> SureVerdict.WATCH
        }

        val verdictReason = when (verdict) {
            SureVerdict.STRONG -> {
                val extras = mutableListOf<String>()
                if (roe != null) extras.add("ROE ${fmt(roe, 0, "%")}")
                if (dy != null && dy >= 5.0) extras.add("Div ${fmt(dy, 1, "%")}")
                else if (effectiveGrowth != null && effectiveGrowth >= 10.0) extras.add("EPS +${fmt(effectiveGrowth, 0, "%")}")
                if (isBank && roa != null) extras.add("ROA ${fmt(roa, 2, "%")}")
                else if (de != null) extras.add("D/E ${fmt(de, 2)}")
                if (!passLiquidity) extras.add("Liq $liqCompact")
                extras.joinToString(" • ").ifBlank { "All core safety checks passed" }
            }
            SureVerdict.WATCH -> {
                val issues = mutableListOf<String>()
                if (!passCoreScreen) issues.add(s.statusReason.ifBlank { "Watch status" })
                if (s.notes.circularDebtRisk) issues.add("Circular debt")
                if (!isBank && de != null && de > 0.6) issues.add("D/E ${fmt(de, 2)}")
                if (isCyclical) issues.add("Cyclical ${s.sector}")
                if (dy == null || dy <= 0.0) issues.add("No dividend")
                if (roe != null && roe < 15.0) issues.add("Low ROE ${fmt(roe, 1, "%")}")
                if (liqPkr < 10_000_000.0) issues.add("Low liq $liqCompact")
                issues.take(2).joinToString(" • ").ifBlank { "Needs closer review" }
            }
            SureVerdict.AVOID -> {
                val issues = mutableListOf<String>()
                if (s.status == "exclude") issues.add("Excluded")
                if (isCyclical && pe != null && pe < 4.0) issues.add("Peak-cycle P/E ${fmt(pe, 1, "x")}")
                if (pe != null && pe > 25.0) issues.add("Expensive P/E ${fmt(pe, 0, "x")}")
                if (pe != null && pe <= 0.0) issues.add("Loss-making")
                if (roe != null && roe < 10.0) issues.add("Weak ROE ${fmt(roe, 1, "%")}")
                if (flags.contains("low_base")) issues.add("Low-base EPS jump")
                if (flags.contains("extreme_fcf_ratio")) issues.add("Cash-flow flag")
                if (!isBank && de != null && de > 1.2) issues.add("High debt ${fmt(de, 2)}")
                if (s.notes.circularDebtRisk) issues.add("Circular debt")
                if (effectiveGrowth == null) issues.add("Missing EPS growth")
                if (dy == null || dy <= 0.0) issues.add("No dividend")
                issues.take(2).joinToString(" • ").ifBlank { "Risk exceeds threshold" }
            }
        }

        return ScoredStock(
            raw = s,
            effectiveGrowth = effectiveGrowth,
            pos52w = pos52w,
            score = finalScore,
            verdict = verdict,
            checks = checks,
            checksPassed = checksPassed,
            verdictReason = verdictReason,
            riskNotes = riskNotes,
            pillars = PillarScores(valScore, profScore, debtScore, divScore, macroScore),
            strengths = strengths,
            detailRisks = detailRisks
        )
    }

    fun buildSectorSummaries(scored: List<ScoredStock>): List<SectorSummary> {
        return scored
            .filter { it.raw.shariah && it.raw.kmi30 }
            .groupBy { it.raw.sector }
            .map { (sector, list) ->
                val avgScore = (list.sumOf { it.score }.toDouble() / list.size).roundToInt()
                val validDiv = list.mapNotNull { it.raw.divYield }
                val avgDiv = if (validDiv.isNotEmpty()) validDiv.average() else null
                val validPe = list.mapNotNull { it.raw.pe }.filter { it > 0.0 }
                val avgPe = if (validPe.isNotEmpty()) validPe.average() else null
                val topPick = list.maxByOrNull { it.score }!!
                val info = PsxReferenceData.SECTOR_MACRO_INFO[sector] ?: PsxReferenceData.DEFAULT_SECTOR_INFO
                SectorSummary(
                    sector = sector,
                    count = list.size,
                    avgScore = avgScore,
                    topPickSymbol = topPick.symbol,
                    topPickScore = topPick.score,
                    avgDivYield = avgDiv,
                    avgPe = avgPe,
                    macro = info
                )
            }
            .sortedByDescending { it.avgScore }
    }

    fun calculateSip(input: SipInput): SipResult {
        val m = input.monthlyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val yrs = input.yearsText.toDoubleOrNull()?.coerceIn(1.0, 30.0) ?: 1.0
        val g = (input.growthText.toDoubleOrNull() ?: 0.0) / 100.0
        val d = (input.divText.toDoubleOrNull() ?: 0.0) / 100.0
        val months = yrs * 12.0
        val r = (g + d) / 12.0
        val invested = m * months
        val fv = if (r > 0.0) {
            m * (((1.0 + r).pow(months) - 1.0) / r) * (1.0 + r)
        } else {
            invested
        }
        return SipResult(
            totalInvested = invested,
            futureValue = fv,
            profitAndDividends = fv - invested,
            annualPassiveDiv = fv * d
        )
    }

    fun fmt(value: Double?, decimals: Int = 1, suffix: String = ""): String {
        if (value == null || !value.isFinite()) return "--"
        return String.format(Locale.US, "%.${decimals}f%s", value, suffix)
    }

    fun fmtCompact(value: Double?): String {
        if (value == null || !value.isFinite()) return "--"
        return when {
            value >= 1_000_000_000.0 -> String.format(Locale.US, "PKR %.2fB", value / 1_000_000_000.0)
            value >= 10_000_000.0 -> String.format(Locale.US, "PKR %.2fCr", value / 10_000_000.0)
            value >= 1_000_000.0 -> String.format(Locale.US, "PKR %.2fM", value / 1_000_000.0)
            else -> fmtPkr(value)
        }
    }

    fun fmtPkr(value: Double): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-PK"))
        return "PKR ${formatter.format(value.roundToLong())}"
    }

    fun isOlderThan6Months(dateStr: String): Boolean {
        if (dateStr.isBlank()) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = sdf.parse(dateStr.take(10)) ?: return false
            val diffDays = (System.currentTimeMillis() - parsed.time) / (1000.0 * 60.0 * 60.0 * 24.0)
            diffDays > 183.0
        } catch (_: Exception) {
            false
        }
    }
}
