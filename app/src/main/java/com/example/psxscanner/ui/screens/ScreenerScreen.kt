package com.example.psxscanner.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.psxscanner.data.ScoreWeights
import com.example.psxscanner.data.ScoredStock
import com.example.psxscanner.data.SortKey
import com.example.psxscanner.data.StatusFilter
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.data.StrategyPreset
import com.example.psxscanner.data.SureVerdict
import com.example.psxscanner.data.VerdictFilter
import com.example.psxscanner.ui.ScannerUiState
import com.example.psxscanner.ui.components.ChecksPill
import com.example.psxscanner.ui.components.DemoBanner
import com.example.psxscanner.ui.components.FooterDisclaimer
import com.example.psxscanner.ui.components.ScannerHeader
import com.example.psxscanner.ui.components.ScorePill
import com.example.psxscanner.ui.components.SelectorDropdown
import com.example.psxscanner.ui.components.TopPickHeroCard
import com.example.psxscanner.ui.components.VerdictBadge
import com.example.psxscanner.ui.components.WarningsBanner
import com.example.psxscanner.ui.theme.AccentEmerald
import com.example.psxscanner.ui.theme.AccentEmeraldBright
import com.example.psxscanner.ui.theme.AccentEmeraldSoft
import com.example.psxscanner.ui.theme.BgDeep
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
import kotlin.math.roundToInt

@Composable
fun ScreenerScreen(
    state: ScannerUiState,
    isWide: Boolean,
    onSyncGitHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpload: () -> Unit,
    onToggleWarnings: () -> Unit,
    onQueryChange: (String) -> Unit,
    onVerdictChange: (VerdictFilter) -> Unit,
    onToggleMoreFilters: () -> Unit,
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
        "All Sectors"
    } else {
        state.filters.sector
    }
    val hasExtraFilters = state.filters.sector != "ALL" ||
        state.filters.status != StatusFilter.ALL ||
        state.filters.liquidity != LiquidityFilter.ANY ||
        state.filters.investableOnly ||
        state.filters.usdOnly ||
        state.filters.lowDebtOnly ||
        state.filters.highDivOnly ||
        state.filters.noCircDebtOnly ||
        state.sortKey != SortKey.VERDICT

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

        item(key = "hero_pick") {
            TopPickHeroCard(
                state = state,
                onOpenStock = onOpenStock
            )
        }

        item(key = "simple_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardDark,
                        unfocusedContainerColor = CardDark,
                        focusedBorderColor = AccentEmerald,
                        unfocusedBorderColor = BorderSlate,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = AccentEmerald
                    )
                )

                // Simple 4-tab verdict filter + compact Filters button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val totalCount = state.strongCount + state.watchVerdictCount + state.avoidCount
                    VerdictChip(
                        label = "All ($totalCount)",
                        selected = state.filters.verdict == VerdictFilter.ALL,
                        activeBg = AccentEmeraldSoft,
                        activeText = AccentEmeraldBright,
                        activeBorder = AccentEmerald,
                        tag = "verdict_all_chip",
                        onClick = { onVerdictChange(VerdictFilter.ALL) }
                    )
                    VerdictChip(
                        label = "Strong (${state.strongCount})",
                        selected = state.filters.verdict == VerdictFilter.STRONG,
                        activeBg = AccentEmeraldSoft,
                        activeText = AccentEmeraldBright,
                        activeBorder = AccentEmerald,
                        tag = "verdict_strong_chip",
                        onClick = { onVerdictChange(VerdictFilter.STRONG) }
                    )
                    VerdictChip(
                        label = "Watch (${state.watchVerdictCount})",
                        selected = state.filters.verdict == VerdictFilter.WATCH,
                        activeBg = WarnAmberSoft,
                        activeText = WarnAmberBright,
                        activeBorder = WarnAmberBorder,
                        tag = "verdict_watch_chip",
                        onClick = { onVerdictChange(VerdictFilter.WATCH) }
                    )
                    VerdictChip(
                        label = "Avoid (${state.avoidCount})",
                        selected = state.filters.verdict == VerdictFilter.AVOID,
                        activeBg = DangerRedSoft,
                        activeText = DangerRedBright,
                        activeBorder = DangerRedBorder,
                        tag = "verdict_avoid_chip",
                        onClick = { onVerdictChange(VerdictFilter.AVOID) }
                    )
                    FilterChip(
                        selected = state.moreFiltersExpanded || hasExtraFilters,
                        onClick = onToggleMoreFilters,
                        modifier = Modifier.testTag("more_filters_chip"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(R.string.action_more_filters),
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CardDark,
                            labelColor = TextMuted,
                            iconColor = TextMuted,
                            selectedContainerColor = CardElevated,
                            selectedLabelColor = TextPrimary,
                            selectedLeadingIconColor = AccentEmeraldBright
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.moreFiltersExpanded || hasExtraFilters,
                            borderColor = BorderSlate,
                            selectedBorderColor = AccentEmerald
                        )
                    )
                }

                // Advanced controls tucked away cleanly until user taps "More Filters"
                AnimatedVisibility(visible = state.moreFiltersExpanded) {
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
                                    label = "Min Liquidity",
                                    selectedText = state.filters.liquidity.label,
                                    options = LiquidityFilter.entries.map { it to it.label },
                                    onSelect = onLiquidityChange,
                                    modifier = Modifier.weight(1f),
                                    testTag = "liquidity_filter_dropdown"
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SelectorDropdown(
                                    label = "Core Status",
                                    selectedText = state.filters.status.label,
                                    options = StatusFilter.entries.map { it to it.label },
                                    onSelect = onStatusChange,
                                    modifier = Modifier.weight(1f),
                                    testTag = "status_filter_dropdown"
                                )
                                SelectorDropdown(
                                    label = "Strategy",
                                    selectedText = state.selectedPreset.label,
                                    options = StrategyPreset.entries.map { it to it.label },
                                    onSelect = onPresetChange,
                                    modifier = Modifier.weight(1f),
                                    testTag = "strategy_preset_dropdown"
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ToggleFilterChip(
                                    label = stringResource(R.string.filter_investable_only),
                                    selected = state.filters.investableOnly,
                                    onClick = onToggleInvestableOnly,
                                    tag = "filter_investable_chip"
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
                                    label = stringResource(R.string.filter_usd),
                                    selected = state.filters.usdOnly,
                                    onClick = onToggleUsd,
                                    tag = "filter_usd_chip"
                                )
                                ToggleFilterChip(
                                    label = stringResource(R.string.filter_no_circ),
                                    selected = state.filters.noCircDebtOnly,
                                    onClick = onToggleNoCircDebt,
                                    tag = "filter_no_circ_chip"
                                )
                            }

                            Text(
                                text = "Sort by",
                                style = MaterialTheme.typography.labelSmall,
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
                                            containerColor = CardElevated,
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onToggleWeights,
                                    modifier = Modifier.testTag("toggle_weights_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Tune,
                                        contentDescription = stringResource(R.string.cd_toggle_weights),
                                        tint = AccentEmeraldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_customize_weights),
                                        color = AccentEmeraldBright,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                if (hasExtraFilters) {
                                    TextButton(
                                        onClick = onResetFilters,
                                        modifier = Modifier.testTag("reset_filters_button")
                                    ) {
                                        Text(
                                            text = "Reset",
                                            color = DangerRedBright,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = state.weightsExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = BorderSlate)
                                    WeightSliderRow("Valuation (P/E & P/B)", state.weights.valuation) {
                                        onWeightsChange(state.weights.copy(valuation = it))
                                    }
                                    WeightSliderRow("Profitability & Growth", state.weights.profitability) {
                                        onWeightsChange(state.weights.copy(profitability = it))
                                    }
                                    WeightSliderRow("Safety (Debt / Bank ROA)", state.weights.debt) {
                                        onWeightsChange(state.weights.copy(debt = it))
                                    }
                                    WeightSliderRow("Dividend Yield", state.weights.dividend) {
                                        onWeightsChange(state.weights.copy(dividend = it))
                                    }
                                    WeightSliderRow("Macro & FX Fit", state.weights.macro) {
                                        onWeightsChange(state.weights.copy(macro = it))
                                    }
                                }
                            }
                        }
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
                SimpleStockCard(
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
private fun VerdictChip(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeText: Color,
    activeBorder: Color,
    tag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = CardDark,
            labelColor = TextMuted,
            selectedContainerColor = activeBg,
            selectedLabelColor = activeText
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = BorderSlate,
            selectedBorderColor = activeBorder
        )
    )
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
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextMuted)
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

@Composable
private fun SimpleStockCard(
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
        "${if (it >= 0.0) "+" else ""}${StockScorer.fmt(it, 2, "%")}"
    } ?: "--"

    val reasonColor = when (stock.verdict) {
        SureVerdict.STRONG -> AccentEmeraldBright
        SureVerdict.WATCH -> WarnAmberBright
        SureVerdict.AVOID -> DangerRedBright
    }

    val peText = when {
        r.pe == null -> "--"
        r.pe <= 0.0 -> "Loss"
        else -> StockScorer.fmt(r.pe, 1, "x")
    }
    val safetyLabel = if (r.isBank) "ROA" else "D/E"
    val safetyValue = if (r.isBank) StockScorer.fmt(r.roa, 2, "%") else StockScorer.fmt(r.debtToEquity, 2)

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
            // Top verdict row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VerdictBadge(verdict = stock.verdict)
                    ChecksPill(passed = stock.checksPassed, total = stock.checks.size)
                }
                ScorePill(score = stock.score)
            }

            // Symbol + Price row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = r.symbol,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "${r.name} • ${r.sector}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = StockScorer.fmt(r.price, 2),
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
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

            // Single clean row of the 4 core numbers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardElevated.copy(alpha = 0.7f))
                    .border(1.dp, BorderSlate.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                MetricCell(
                    label = "P/E",
                    value = peText,
                    modifier = Modifier.weight(1f),
                    valueColor = if (r.pe != null && r.pe <= 0.0) DangerRedBright else TextPrimary
                )
                MetricCell(
                    label = "ROE",
                    value = StockScorer.fmt(r.roe, 1, "%"),
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    label = "Div %",
                    value = StockScorer.fmt(r.divYield, 1, "%"),
                    modifier = Modifier.weight(1f),
                    valueColor = if ((r.divYield ?: 0.0) >= 5.0) AccentEmeraldBright else TextPrimary
                )
                MetricCell(
                    label = safetyLabel,
                    value = safetyValue,
                    modifier = Modifier.weight(1f)
                )
            }

            // Single plain-English reason
            Text(
                text = stock.verdictReason,
                style = MaterialTheme.typography.labelMedium,
                color = reasonColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
            fontSize = 12.5.sp,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
