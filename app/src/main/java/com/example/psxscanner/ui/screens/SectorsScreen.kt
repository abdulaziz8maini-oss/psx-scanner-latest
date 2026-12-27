package com.example.psxscanner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.psxscanner.R
import com.example.psxscanner.data.SectorSummary
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.ui.ScannerUiState
import com.example.psxscanner.ui.components.FooterDisclaimer
import com.example.psxscanner.ui.components.ScannerHeader
import com.example.psxscanner.ui.components.ScorePill
import com.example.psxscanner.ui.theme.AccentEmerald
import com.example.psxscanner.ui.theme.BgDeep
import com.example.psxscanner.ui.theme.BorderSlate
import com.example.psxscanner.ui.theme.CardDark
import com.example.psxscanner.ui.theme.CardElevated
import com.example.psxscanner.ui.theme.JetBrainsMono
import com.example.psxscanner.ui.theme.TextMuted
import com.example.psxscanner.ui.theme.TextPrimary
import com.example.psxscanner.ui.theme.WarnAmberBright

@Composable
fun SectorsScreen(
    state: ScannerUiState,
    isWide: Boolean,
    onSyncGitHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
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

        item(key = "title") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.sector_matrix_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${state.sectorSummaries.size} active KMI-30 sectors ranked by average fundamental score",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }

        if (isWide) {
            val rows = state.sectorSummaries.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { summary ->
                        SectorCard(summary = summary, modifier = Modifier.weight(1f))
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(
                items = state.sectorSummaries,
                key = { it.sector }
            ) { summary ->
                SectorCard(summary = summary, modifier = Modifier.fillMaxWidth())
            }
        }

        item(key = "footer") {
            FooterDisclaimer(modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun SectorCard(
    summary: SectorSummary,
    modifier: Modifier = Modifier
) {
    val avgDivText = summary.avgDivYield?.let { StockScorer.fmt(it, 1, "%") } ?: "--"
    val avgPeText = summary.avgPe?.let { StockScorer.fmt(it, 1, "x") } ?: "--"

    Surface(
        modifier = modifier,
        color = CardElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${summary.sector} (${summary.count})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.padding(start = 8.dp))
                ScorePill(score = summary.avgScore)
            }

            Text(
                text = summary.macro.desc,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectorMetaItem(
                        label = "Top Pick",
                        value = "${summary.topPickSymbol} (${summary.topPickScore})",
                        valueColor = TextPrimary,
                        mono = true,
                        modifier = Modifier.weight(1f)
                    )
                    SectorMetaItem(
                        label = "Avg Div Yield",
                        value = avgDivText,
                        valueColor = AccentEmerald,
                        mono = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectorMetaItem(
                        label = "Avg P/E",
                        value = avgPeText,
                        mono = true,
                        modifier = Modifier.weight(1f)
                    )
                    SectorMetaItem(
                        label = "Interest Rate",
                        value = summary.macro.rate,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectorMetaItem(
                        label = "USD Impact",
                        value = summary.macro.usd,
                        modifier = Modifier.weight(1f)
                    )
                    SectorMetaItem(
                        label = "Key Risk",
                        value = summary.macro.risk,
                        valueColor = WarnAmberBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SectorMetaItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary,
    mono: Boolean = false
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Text(
            text = value,
            fontFamily = if (mono) JetBrainsMono else MaterialTheme.typography.bodySmall.fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
