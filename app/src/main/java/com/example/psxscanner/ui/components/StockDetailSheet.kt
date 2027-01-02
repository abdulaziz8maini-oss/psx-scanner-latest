package com.example.psxscanner.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.psxscanner.R
import com.example.psxscanner.data.ScoredStock
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.data.SureVerdict
import com.example.psxscanner.ui.theme.AccentEmerald
import com.example.psxscanner.ui.theme.AccentEmeraldBorder
import com.example.psxscanner.ui.theme.AccentEmeraldBright
import com.example.psxscanner.ui.theme.AccentEmeraldSoft
import com.example.psxscanner.ui.theme.BgDeep
import com.example.psxscanner.ui.theme.BlueSky
import com.example.psxscanner.ui.theme.BorderSlate
import com.example.psxscanner.ui.theme.CardDark
import com.example.psxscanner.ui.theme.CardElevated
import com.example.psxscanner.ui.theme.DangerRedBorder
import com.example.psxscanner.ui.theme.DangerRedBright
import com.example.psxscanner.ui.theme.DangerRedSoft
import com.example.psxscanner.ui.theme.JetBrainsMono
import com.example.psxscanner.ui.theme.TextMuted
import com.example.psxscanner.ui.theme.TextPrimary
import com.example.psxscanner.ui.theme.WarnAmberBorder
import com.example.psxscanner.ui.theme.WarnAmberBright
import com.example.psxscanner.ui.theme.WarnAmberSoft

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StockDetailSheet(
    stock: ScoredStock,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val r = stock.raw
    val isBank = stock.isBank

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardDark,
        contentColor = TextPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${r.symbol} — ${r.name} (Score: ${stock.score}/100)",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Sector: ${r.sector} | Group: ${r.notes.group} | Market Cap: ${StockScorer.fmtCompact(r.marketCap)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close_modal),
                        tint = TextMuted
                    )
                }
            }

            // Clear Sure Verdict box
            val (vBg, vBorder, vFg, vTitle) = when (stock.verdict) {
                SureVerdict.STRONG -> Triple(
                    AccentEmeraldSoft, AccentEmeraldBorder, AccentEmeraldBright
                ).let { listOf(it.first, it.second, it.third, "STRONG PICK — ${stock.checksPassed}/6 Checks Passed") }
                SureVerdict.WATCH -> Triple(
                    WarnAmberSoft, WarnAmberBorder, WarnAmberBright
                ).let { listOf(it.first, it.second, it.third, "WATCH — ${stock.checksPassed}/6 Checks Passed") }
                SureVerdict.AVOID -> Triple(
                    DangerRedSoft, DangerRedBorder, DangerRedBright
                ).let { listOf(it.first, it.second, it.third, "AVOID — ${stock.checksPassed}/6 Checks Passed") }
            }
            @Suppress("UNCHECKED_CAST")
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = vBg as androidx.compose.ui.graphics.Color,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, vBorder as androidx.compose.ui.graphics.Color)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = vTitle as String,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vFg as androidx.compose.ui.graphics.Color
                    )
                    Text(
                        text = stock.verdictReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                }
            }

            // 6-Point Exact Verification Checklist
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.modal_checklist_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    stock.checks.forEach { chk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (chk.passed) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel,
                                contentDescription = if (chk.passed) "Passed" else "Failed",
                                tint = if (chk.passed) AccentEmeraldBright else DangerRedBright,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chk.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (chk.passed) TextPrimary else DangerRedBright
                                )
                                Text(
                                    text = chk.detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }

            // Badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ScannerBadge(
                    text = if (r.kmi30) "KMI-30 Blue Chip" else "KMI Shariah Compliant",
                    tone = if (r.kmi30) BadgeTone.KMI30 else BadgeTone.KMI
                )
                ScannerBadge("FX: ${r.notes.usdHedge}", BadgeTone.USD)
                ScannerBadge("Rates: ${r.notes.rateImpact}", BadgeTone.NEUTRAL)
                r.flags.forEach { ScannerBadge(it, BadgeTone.RISK) }
            }

            // Metrics strip
            val metrics = buildList {
                add("Price" to "PKR ${StockScorer.fmt(r.price, 2)}")
                val w52 = if (r.week52Low != null && r.week52High != null) {
                    "${StockScorer.fmt(r.week52Low, 1)} – ${StockScorer.fmt(r.week52High, 1)}"
                } else "--"
                add("52W Low / High" to w52)
                add("52W Position %" to StockScorer.fmt(stock.pos52w, 1, "%"))
                add("EPS (TTM)" to (r.eps?.let { "PKR ${StockScorer.fmt(it, 2)}" } ?: "--"))
                add("DPS (FY)" to (r.dividendPerShare?.let { "PKR ${StockScorer.fmt(it, 2)}" } ?: "--"))
                add("FCF / Net Profit" to (if (isBank) "--" else StockScorer.fmt(r.fcfToNetIncome, 2, "x")))
                add("Net Margin" to StockScorer.fmt(r.netMargin, 1, "%"))
                add("Traded Today" to StockScorer.fmtCompact(r.tradedValueToday))
                add("Next Ex-Div" to (r.nextExDivDate ?: "--"))
                if (isBank) {
                    add("ROA" to StockScorer.fmt(r.roa, 2, "%"))
                    add(
                        "NPL / CASA / CAR" to
                            "${StockScorer.fmt(r.npl, 1, "%")} / ${StockScorer.fmt(r.casa, 1, "%")} / ${StockScorer.fmt(r.car, 1, "%")}"
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                metrics.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { (lbl, value) ->
                            MetricBox(label = lbl, value = value, modifier = Modifier.weight(1f))
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            // 5 Pillar Score Bars
            val p = stock.pillars
            val pillars = listOf(
                "Valuation (P/E & P/B)" to p.valScore,
                "Profitability, Growth & Cash Conversion" to p.profScore,
                (if (isBank) "Bank Strength (ROA / NPL / CASA / CAR)" else "Balance Sheet Safety (Low Debt)") to p.debtScore,
                "Dividend Yield" to p.divScore,
                "Macro & FX Fit" to p.macroScore
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                pillars.forEach { (name, value) ->
                    PillarBarRow(name = name, value = value)
                }
            }

            // Strengths card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AccentEmeraldBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = AccentEmeraldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.modal_strengths_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = AccentEmeraldBright
                        )
                    }
                    stock.strengths.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Risks card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, DangerRedBorder)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = DangerRedBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.modal_risks_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = DangerRedBright
                        )
                    }
                    stock.detailRisks.forEach { item ->
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Provenance
            Text(
                text = "Price Source: ${r.priceSource ?: "--"} (${r.priceAsOf ?: "--"}) | Fundamentals As Of: ${r.fundamentalsAsOf ?: "--"}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            // External links
            val safeSym = Uri.encode(r.symbol)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExternalLinkButton(
                    text = stringResource(R.string.modal_verify_psx),
                    tag = "verify_psx_link_button",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://dps.psx.com.pk/company/$safeSym"))
                        runCatching { context.startActivity(intent) }
                    }
                )
                ExternalLinkButton(
                    text = stringResource(R.string.modal_chart_tv),
                    tag = "chart_tv_link_button",
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tradingview.com/symbols/PSX-$safeSym/"))
                        runCatching { context.startActivity(intent) }
                    }
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CardElevated)
            .border(1.dp, BorderSlate, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = TextPrimary,
            maxLines = 2
        )
    }
}

@Composable
private fun PillarBarRow(
    name: String,
    value: Int?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CardElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (value != null) "$value / 100" else "Excluded (No Data)",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (value != null) TextPrimary else TextMuted
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(BgDeep)
        ) {
            val fraction = ((value ?: 0) / 100f).coerceIn(0f, 1f)
            if (fraction > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(AccentEmerald)
                )
            }
        }
    }
}

@Composable
private fun ExternalLinkButton(
    text: String,
    tag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, BorderSlate),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CardElevated,
            contentColor = BlueSky
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}
