package com.example.psxscanner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FilterAltOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.psxscanner.R
import com.example.psxscanner.data.LiquidityFilter
import com.example.psxscanner.data.PsxReferenceData
import com.example.psxscanner.data.ScoreWeights
import com.example.psxscanner.data.ScoredStock
import com.example.psxscanner.data.SortKey
import com.example.psxscanner.data.StatusFilter
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.data.StrategyPreset
import com.example.psxscanner.ui.ScannerUiState
import com.example.psxscanner.ui.components.BadgeTone
import com.example.psxscanner.ui.components.DemoBanner
import com.example.psxscanner.ui.components.FooterDisclaimer
import com.example.psxscanner.ui.components.KpiGridSection
import com.example.psxscanner.ui.components.ScannerBadge
import com.example.psxscanner.ui.components.ScannerHeader
import com.example.psxscanner.ui.components.ScorePill
import com.example.psxscanner.ui.components.SelectorDropdown
import com.example.psxscanner.ui.components.WarningsBanner
import com.example.psxscanner.ui.theme.AccentEmerald
import com.example.psxscanner.ui.theme.AccentEmeraldBorder
import com.example.psxscanner.ui.theme.AccentEmeraldBright
import com.example.psxscanner.ui.theme.AccentEmeraldSoft
import com.example.psxscanner.ui.theme.BgDeep
import com.example.psxscanner.ui.theme.BorderSlate
import com.example.psxscanner.ui.theme.CardDark
import com.example.psxscanner.ui.theme.CardElevated
import com.example.psxscanner.ui.theme.DangerRedBright
import com.example.psxscanner.ui.theme.JetBrainsMono
import com.example.psxscanner.ui.theme.TextMuted
import com.example.psxscanner.ui.theme.TextPrimary
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScreenerScreen(
    state: ScannerUiState,
    isWide: Boolean,
    onSyncGitHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpload: () -> Unit,
    onToggleWarnings: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSectorChange: (String) -> Unit,
    onStatusChange: (StatusFilter) -> Unit,
    onLiquidityChange: (LiquidityFilter) -> Unit,
    onPresetChange: (StrategyPreset) -> Unit,
    onToggleWeights: () -> Unit,
    onWeightsChange: (ScoreWeights) -> Unit,
    onToggleInvestableOnly: () -> Unit,
    onToggleUsd: () -> Unit,
    onToggleLowDebt: () -> Unit,
    onToggleHighDiv: () -> Unit,
    onToggleNoCircDebt: () -> Unit,
    onResetFilters: () -> Unit,
    onSelectSort: (SortKey) -> Unit,
    onOpenStock: (ScoredStock) -> Unit,
    modifier: Modifier = Modifier
) {
    val sectorOptions = listOf("ALL" to "All Sectors (${state.sectors.size})") +
        state.sectors.map { it to it }
    val selectedSectorLabel = if (state.filters.sector == "ALL") {
        "All Sectors (${state.sectors.size})"
    } else {
        state.filters.sector
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BgDeep),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            ScannerHeader(
                dataset = state.dataset,
                isSyncing = state.isSyncing,
                onSyncGitHub = onSyncGitHub,
                onOpenSettings = onOpenSettings,
                onUpload = onUpload
            )
        }

        if (state.dataset.isDemo) {
            item(key = "demo_banner") { DemoBanner() }
        }

        if (state.dataset.warnings.isNotEmpty()) {
            item(key = "warnings_banner") {
                WarningsBanner(
                    warnings = state.dataset.warnings,
                    expanded = state.warningsExpanded,
                    onToggle = onToggleWarnings
                )
            }
        }

        item(key = "kpis") {
            KpiGridSection(state = state, isWide = isWide)
        }

        item(key = "controls_panel") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = state.filters.query,
                        onValueChange = onQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input"),
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = TextMuted
                            )
                        },
                        trailingIcon = {
                            if (state.filters.query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = CardElevated,
                            unfocusedContainerColor = CardElevated,
                            focusedBorderColor = AccentEmerald,
                            unfocusedBorderColor = BorderSlate,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = AccentEmerald
                        )
                    )

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectorDropdown(
                                label = "Sector",
                                selectedText = selectedSectorLabel,
                                options = sectorOptions,
                                onSelect = onSectorChange,
                                modifier = Modifier.weight(1f),
                                testTag = "sector_filter_dropdown"
                            )
                            SelectorDropdown(
                                label = "Status",
                                selectedText = state.filters.status.label,
                                options = StatusFilter.entries.map { it to it.label },
                                onSelect = onStatusChange,
                                modifier = Modifier.weight(1f),
                                testTag = "status_filter_dropdown"
                            )
                            SelectorDropdown(
                                label = "Min Liquidity",
                                selectedText = state.filters.liquidity.label,
                                options = LiquidityFilter.entries.map { it to it.label },
                                onSelect = onLiquidityChange,
                                modifier = Modifier.weight(1f),
                                testTag = "liquidity_filter_dropdown"
                            )
                            SelectorDropdown(
                                label = "Strategy Preset",
                                selectedText = state.selectedPreset.label,
                                options = StrategyPreset.entries.map { it to it.label },
                                onSelect = onPresetChange,
                                modifier = Modifier.weight(1f),
                                testTag = "strategy_preset_dropdown"
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectorDropdown(
                                label = "Sector",
                                selectedText = selectedSectorLabel,
                                options = sectorOptions,
                                onSelect = onSectorChange,
                                modifier = Modifier.weight(1f),
                                testTag = "sector_filter_dropdown"
                            )
                            SelectorDropdown(
                                label = "Status",
                                selectedText = state.filters.status.label,
                                options = StatusFilter.entries.map { it to it.label },
                                onSelect = onStatusChange,
                                modifier = Modifier.weight(1f),
                                testTag = "status_filter_dropdown"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectorDropdown(
                                label = "Min Liquidity",
                                selectedText = state.filters.liquidity.label,
                                options = LiquidityFilter.entries.map { it to it.label },
                                onSelect = onLiquidityChange,
                                modifier = Modifier.weight(1f),
                                testTag = "liquidity_filter_dropdown"
                            )
                            SelectorDropdown(
                                label = "Strategy Preset",
                                selectedText = state.selectedPreset.label,
                                options = StrategyPreset.entries.map { it to it.label },
                                onSelect = onPresetChange,
                                modifier = Modifier.weight(1f),
                                testTag = "strategy_preset_dropdown"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToggleFilterChip(
                            label = stringResource(R.string.filter_investable_only),
                            selected = state.filters.investableOnly,
                            onClick = onToggleInvestableOnly,
                            tag = "filter_investable_chip"
                        )
                        ToggleFilterChip(
                            label = stringResource(R.string.filter_usd),
                            selected = state.filters.usdOnly,
                            onClick = onToggleUsd,
                            tag = "filter_usd_chip"
                        )
                        ToggleFilterChip(
                            label = stringResource(R.string.filter_low_debt),
                            selected = state.filters.lowDebtOnly,
                            onClick = onToggleLowDebt,
                            tag = "filter_low_debt_chip"
                        )
                        ToggleFilterChip(
                            label = stringResource(R.string.filter_high_div),
                            selected = state.filters.highDivOnly,
                            onClick = onToggleHighDiv,
                            tag = "filter_high_div_chip"
                        )
                        ToggleFilterChip(
                            label = stringResource(R.string.filter_no_circ),
                            selected = state.filters.noCircDebtOnly,
                            onClick = onToggleNoCircDebt,
                            tag = "filter_no_circ_chip"
                        )
                    }

                    OutlinedButton(
                        onClick = onToggleWeights,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_weights_button"),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.weightsExpanded) AccentEmerald else BorderSlate
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (state.weightsExpanded) AccentEmeraldSoft else CardElevated,
                            contentColor = if (state.weightsExpanded) AccentEmeraldBright else TextPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = stringResource(R.string.cd_toggle_weights),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_customize_weights),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    AnimatedVisibility(visible = state.weightsExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = BorderSlate)
                            WeightSliderRow(
                                label = "Valuation (P/E & P/B)",
                                value = state.weights.valuation,
                                onValueChange = { onWeightsChange(state.weights.copy(valuation = it)) }
                            )
                            WeightSliderRow(
                                label = "Profitability & Cash Conversion",
                                value = state.weights.profitability,
                                onValueChange = { onWeightsChange(state.weights.copy(profitability = it)) }
                            )
                            WeightSliderRow(
                                label = "Safety (Debt / Bank Quality)",
                                value = state.weights.debt,
                                onValueChange = { onWeightsChange(state.weights.copy(debt = it)) }
                            )
                            WeightSliderRow(
                                label = "Dividend Yield",
                                value = state.weights.dividend,
                                onValueChange = { onWeightsChange(state.weights.copy(dividend = it)) }
                            )
                            WeightSliderRow(
                                label = "Macro & FX Fit",
                                value = state.weights.macro,
                                onValueChange = { onWeightsChange(state.weights.copy(macro = it)) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "sort_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sort Results (${state.filteredStocks.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SortKey.entries.forEach { key ->
                        val active = state.sortKey == key
                        FilterChip(
                            selected = active,
                            onClick = { onSelectSort(key) },
                            modifier = Modifier.testTag("sort_${key.name.lowercase()}"),
                            label = {
                                Text(
                                    text = key.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            trailingIcon = if (active) {
                                {
                                    Icon(
                                        imageVector = if (state.sortAsc) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                        contentDescription = if (state.sortAsc) "Ascending" else "Descending",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = CardDark,
                                labelColor = TextMuted,
                                selectedContainerColor = AccentEmeraldSoft,
                                selectedLabelColor = AccentEmeraldBright,
                                selectedTrailingIconColor = AccentEmeraldBright
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = BorderSlate,
                                selectedBorderColor = AccentEmerald
                            )
                        )
                    }
                }
            }
        }

        if (state.filteredStocks.isEmpty()) {
            item(key = "empty_state") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CardDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSlate)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FilterAltOff,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = stringResource(R.string.empty_stocks_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.empty_stocks_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        TextButton(
                            onClick = onResetFilters,
                            modifier = Modifier.testTag("reset_filters_button")
                        ) {
                            Text("Reset All Filters", color = AccentEmeraldBright)
                        }
                    }
                }
            }
        } else {
            items(
                items = state.filteredStocks,
                key = { it.symbol }
            ) { stock ->
                StockCard(
                    stock = stock,
                    onClick = { onOpenStock(stock) }
                )
            }
        }

        item(key = "footer") {
            FooterDisclaimer(modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun ToggleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = CardElevated,
            labelColor = TextPrimary,
            selectedContainerColor = AccentEmeraldSoft,
            selectedLabelColor = AccentEmeraldBright
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = BorderSlate,
            selectedBorderColor = AccentEmerald
        )
    )
}

@Composable
private fun WeightSliderRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Text(
                text = "$value%",
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = AccentEmeraldBright
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 0f..50f,
            colors = SliderDefaults.colors(
                thumbColor = AccentEmerald,
                activeTrackColor = AccentEmerald,
                inactiveTrackColor = CardElevated
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StockCard(
    stock: ScoredStock,
    onClick: () -> Unit
) {
    val r = stock.raw
    val chg = r.changePct
    val chgColor = when {
        chg == null -> TextMuted
        chg >= 0.0 -> AccentEmeraldBright
        else -> DangerRedBright
    }
    val chgText = chg?.let {
        val sign = if (it >= 0.0) "+" else ""
        "($sign${StockScorer.fmt(it, 2, "%")})"
    } ?: "(--)"

    val peText = when {
        r.pe == null -> "--"
        r.pe <= 0.0 -> "Loss"
        else -> StockScorer.fmt(r.pe, 1, "x")
    }
    val peColor = if (r.pe != null && r.pe <= 0.0) DangerRedBright else TextPrimary

    val epsGrColor = when {
        r.epsGrowth == null -> TextMuted
        r.epsGrowth >= 0.0 -> AccentEmeraldBright
        else -> DangerRedBright
    }

    val debtText = if (r.isBank) "N/A (Bank)" else StockScorer.fmt(r.debtToEquity, 2)
    val range52Text = if (r.week52Low != null && r.week52High != null) {
        "${StockScorer.fmt(r.week52Low, 0)} – ${StockScorer.fmt(r.week52High, 0)}"
    } else "--"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stock_card_${r.symbol}")
            .clickable(onClick = onClick),
        color = CardDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScorePill(score = stock.score)

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = r.symbol,
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = TextPrimary
                        )
                        ScannerBadge(
                            text = if (r.kmi30) "KMI-30" else "KMI",
                            tone = if (r.kmi30) BadgeTone.KMI30 else BadgeTone.KMI
                        )
                    }
                    Text(
                        text = "${r.name} • ${r.notes.group}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = r.sector,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = StockScorer.fmt(r.price, 2),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = chgText,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        color = chgColor
                    )
                }
            }

            // Metrics grid (2 clean rows of 4 cells)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardElevated.copy(alpha = 0.65f))
                    .border(1.dp, BorderSlate.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    MetricCell("P/E", peText, Modifier.weight(1f), peColor)
                    MetricCell("P/B", StockScorer.fmt(r.pb, 2, "x"), Modifier.weight(1f))
                    MetricCell("ROE", StockScorer.fmt(r.roe, 1, "%"), Modifier.weight(1f))
                    MetricCell("Div Yield", StockScorer.fmt(r.divYield, 1, "%"), Modifier.weight(1f), AccentEmeraldBright)
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    MetricCell("EPS Gr", StockScorer.fmt(r.epsGrowth, 1, "%"), Modifier.weight(1f), epsGrColor)
                    MetricCell("Debt/Eq", debtText, Modifier.weight(1f), if (r.isBank) TextMuted else TextPrimary)
                    MetricCell("52W Range", range52Text, Modifier.weight(1.25f))
                    MetricCell("52W Pos", StockScorer.fmt(stock.pos52w, 1, "%"), Modifier.weight(0.75f))
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                when (r.status) {
                    "investable" -> ScannerBadge("Passes basic screen", BadgeTone.LIVE)
                    "watch" -> ScannerBadge("Watch", BadgeTone.WATCH)
                    else -> ScannerBadge("Exclude", BadgeTone.RISK)
                }
                if (r.tradedValueToday != null) {
                    val liqTone = if (r.tradedValueToday >= 50_000_000.0) BadgeTone.LIVE
                    else if (r.tradedValueToday >= 10_000_000.0) BadgeTone.NEUTRAL
                    else BadgeTone.RISK
                    ScannerBadge("Liq ${StockScorer.fmtCompact(r.tradedValueToday).removePrefix("PKR ")}", liqTone)
                }
                if (r.sector in PsxReferenceData.CYCLICAL_SECTORS && r.pe != null && r.pe > 0.0 && r.pe < 4.5) {
                    ScannerBadge("Cyclical P/E", BadgeTone.WATCH)
                }
                r.flags.forEach { flag ->
                    ScannerBadge(flag, BadgeTone.RISK)
                }
                if (r.notes.usdHedge.contains("Strong")) {
                    ScannerBadge("USD Hedge", BadgeTone.USD)
                }
                if (r.notes.usdHedge.contains("Importer")) {
                    ScannerBadge("Import Cost", BadgeTone.RISK)
                }
                if (r.notes.circularDebtRisk) {
                    ScannerBadge("Circular Debt", BadgeTone.RISK)
                }
                if (!r.isBank && r.fcfToNetIncome != null && r.fcfToNetIncome >= 0.8 && r.fcfToNetIncome <= 3.0) {
                    ScannerBadge("Cash ${StockScorer.fmt(r.fcfToNetIncome, 2, "x")}", BadgeTone.LIVE)
                }
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
