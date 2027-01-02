package com.example.psxscanner.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.psxscanner.R
import com.example.psxscanner.data.PsxDataset
import com.example.psxscanner.data.PsxRepository
import com.example.psxscanner.data.ScoredStock
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.data.SureVerdict
import com.example.psxscanner.ui.ScannerUiState
import com.example.psxscanner.ui.theme.AccentEmerald
import com.example.psxscanner.ui.theme.AccentEmeraldBorder
import com.example.psxscanner.ui.theme.AccentEmeraldBright
import com.example.psxscanner.ui.theme.AccentEmeraldSoft
import com.example.psxscanner.ui.theme.BlueSky
import com.example.psxscanner.ui.theme.BlueSkyBorder
import com.example.psxscanner.ui.theme.BlueSkySoft
import com.example.psxscanner.ui.theme.BorderSlate
import com.example.psxscanner.ui.theme.CardDark
import com.example.psxscanner.ui.theme.CardElevated
import com.example.psxscanner.ui.theme.DangerRedBannerBg
import com.example.psxscanner.ui.theme.DangerRedBannerBorder
import com.example.psxscanner.ui.theme.DangerRedBorder
import com.example.psxscanner.ui.theme.DangerRedBright
import com.example.psxscanner.ui.theme.DangerRedLight
import com.example.psxscanner.ui.theme.DangerRedSoft
import com.example.psxscanner.ui.theme.JetBrainsMono
import com.example.psxscanner.ui.theme.Kmi30Bg
import com.example.psxscanner.ui.theme.Kmi30Border
import com.example.psxscanner.ui.theme.Kmi30Text
import com.example.psxscanner.ui.theme.KmiBg
import com.example.psxscanner.ui.theme.KmiBorder
import com.example.psxscanner.ui.theme.TextMuted
import com.example.psxscanner.ui.theme.TextPrimary
import com.example.psxscanner.ui.theme.WarnAmberBorder
import com.example.psxscanner.ui.theme.WarnAmberBright
import com.example.psxscanner.ui.theme.WarnAmberLight
import com.example.psxscanner.ui.theme.WarnAmberSoft

enum class BadgeTone {
    NEUTRAL, LIVE, DEMO, KMI, KMI30, USD, RISK, WATCH
}

@Composable
fun ScannerBadge(
    text: String,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when (tone) {
        BadgeTone.LIVE -> Triple(AccentEmeraldSoft, AccentEmerald, AccentEmeraldBorder)
        BadgeTone.DEMO -> Triple(WarnAmberSoft, WarnAmberBright, WarnAmberBorder)
        BadgeTone.KMI -> Triple(KmiBg, AccentEmeraldBright, KmiBorder)
        BadgeTone.KMI30 -> Triple(Kmi30Bg, Kmi30Text, Kmi30Border)
        BadgeTone.USD -> Triple(BlueSkySoft, BlueSky, BlueSkyBorder)
        BadgeTone.RISK -> Triple(DangerRedSoft, DangerRedBright, DangerRedBorder)
        BadgeTone.WATCH -> Triple(WarnAmberSoft, WarnAmberBright, WarnAmberBorder)
        BadgeTone.NEUTRAL -> Triple(CardElevated, TextPrimary, BorderSlate)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ScorePill(
    score: Int,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when {
        score >= 80 -> Triple(Color(0x3310B981), AccentEmeraldBright, AccentEmeraldBorder)
        score >= 68 -> Triple(Color(0x2E38BDF8), BlueSky, BlueSkyBorder)
        score >= 52 -> Triple(Color(0x2EF59E0B), WarnAmberBright, WarnAmberBorder)
        else -> Triple(Color(0x2EEF4444), DangerRedBright, DangerRedBorder)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = score.toString(),
            color = fg,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
    }
}

@Composable
fun VerdictBadge(
    verdict: SureVerdict,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when (verdict) {
        SureVerdict.STRONG -> Triple(AccentEmeraldSoft, AccentEmeraldBright, AccentEmeraldBorder)
        SureVerdict.WATCH -> Triple(WarnAmberSoft, WarnAmberBright, WarnAmberBorder)
        SureVerdict.AVOID -> Triple(DangerRedSoft, DangerRedBright, DangerRedBorder)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = verdict.shortLabel,
            color = fg,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
    }
}

@Composable
fun ChecksPill(
    passed: Int,
    total: Int = 6,
    modifier: Modifier = Modifier
) {
    val (bg, fg, border) = when {
        passed == total -> Triple(AccentEmeraldSoft, AccentEmeraldBright, AccentEmeraldBorder)
        passed >= 4 -> Triple(CardElevated, TextPrimary, BorderSlate)
        else -> Triple(DangerRedSoft, DangerRedBright, DangerRedBorder)
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$passed/$total ✓",
            color = fg,
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.5.sp,
            maxLines = 1
        )
    }
}

@Composable
fun ScannerHeader(
    dataset: PsxDataset,
    isSyncing: Boolean,
    onSyncGitHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpload: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AccentEmeraldSoft)
                    .border(1.dp, AccentEmeraldBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShowChart,
                    contentDescription = null,
                    tint = AccentEmeraldBright,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (dataset.isDemo) "Demo Data Only" else "Live • ${dataset.lastUpdated}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dataset.isDemo) WarnAmberBright else AccentEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OutlinedButton(
                onClick = onSyncGitHub,
                enabled = !isSyncing,
                modifier = Modifier.testTag("sync_github_button"),
                border = BorderStroke(1.dp, AccentEmeraldBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AccentEmeraldSoft,
                    contentColor = AccentEmeraldBright,
                    disabledContainerColor = AccentEmeraldSoft,
                    disabledContentColor = AccentEmeraldBright.copy(alpha = 0.7f)
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = AccentEmeraldBright,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CloudSync,
                        contentDescription = stringResource(R.string.cd_sync_github),
                        modifier = Modifier.size(16.dp),
                        tint = AccentEmeraldBright
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = stringResource(
                        if (isSyncing) R.string.action_syncing_github else R.string.action_sync_github
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("github_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_github_settings),
                    tint = TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun DemoBanner(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = DangerRedBannerBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, DangerRedBannerBorder)
    ) {
        Text(
            text = stringResource(R.string.demo_banner_text),
            color = DangerRedLight,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
    }
}

@Composable
fun WarningsBanner(
    warnings: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (warnings.isEmpty()) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("warnings_banner")
            .clickable(onClick = onToggle),
        color = WarnAmberSoft,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, WarnAmberBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = WarnAmberBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${stringResource(R.string.warnings_title)} (${warnings.size})",
                    color = WarnAmberBright,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse warnings" else "Expand warnings",
                    tint = WarnAmberBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    warnings.forEach { w ->
                        Text(
                            text = "• $w",
                            color = WarnAmberLight,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TopPickHeroCard(
    state: ScannerUiState,
    onOpenStock: (ScoredStock) -> Unit,
    modifier: Modifier = Modifier
) {
    val top = state.topPick
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (top != null) {
            val r = top.raw
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top_pick_hero_card")
                    .clickable { onOpenStock(top) },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, AccentEmeraldBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF0E2A2B), Color(0xFF111827))
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#1 TOP VERIFIED PICK",
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = AccentEmeraldBright
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ChecksPill(passed = top.checksPassed, total = top.checks.size)
                            ScorePill(score = top.score)
                        }
                    }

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
                                fontSize = 24.sp,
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
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "PKR ${StockScorer.fmt(r.price, 2)}",
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = TextPrimary
                            )
                            val chg = r.changePct
                            Text(
                                text = chg?.let {
                                    "${if (it >= 0) "+" else ""}${StockScorer.fmt(it, 2, "%")}"
                                } ?: "--",
                                fontFamily = JetBrainsMono,
                                fontSize = 11.5.sp,
                                color = if ((chg ?: 0.0) >= 0.0) AccentEmeraldBright else DangerRedBright
                            )
                        }
                    }

                    Text(
                        text = top.verdictReason,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = AccentEmeraldBright
                    )
                }
            }
        }

        // Clean 3-stat verdict overview strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryStatChip(
                label = "Strong",
                value = state.strongCount.toString(),
                accent = AccentEmeraldBright,
                modifier = Modifier.weight(1f)
            )
            SummaryStatChip(
                label = "Watch",
                value = state.watchVerdictCount.toString(),
                accent = WarnAmberBright,
                modifier = Modifier.weight(1f)
            )
            SummaryStatChip(
                label = "Avoid",
                value = state.avoidCount.toString(),
                accent = DangerRedBright,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CardDark,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = accent
            )
        }
    }
}

@Composable
fun KpiGridSection(
    state: ScannerUiState,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    TopPickHeroCard(
        state = state,
        onOpenStock = {},
        modifier = modifier
    )
}

@Composable
fun KpiCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextPrimary
) {
    Surface(
        modifier = modifier,
        color = CardDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSlate)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = AccentEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun <T> SelectorDropdown(
    label: String,
    selectedText: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
                .clickable { expanded = true },
            color = CardElevated,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, BorderSlate)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                    Text(
                        text = selectedText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = "Select $label",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = CardElevated
        ) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    }
                )
            }
        }
    }
}

@Composable
fun FooterDisclaimer(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(color = BorderSlate)
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.footer_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun GitHubSyncSettingsDialog(
    currentUrl: String,
    autoRefreshEnabled: Boolean,
    onDismiss: () -> Unit,
    onSaveAndSync: (String, Boolean) -> Unit,
    onReloadBundled: () -> Unit,
    onUploadJson: () -> Unit = {}
) {
    var urlText by remember(currentUrl) { mutableStateOf(currentUrl) }
    var autoRefresh by remember(autoRefreshEnabled) { mutableStateOf(autoRefreshEnabled) }
    val isValidHttps = urlText.trim().startsWith("https://", ignoreCase = true)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardDark,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        title = {
            Text(
                text = stringResource(R.string.github_settings_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.github_auto_refresh_label),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(R.string.github_auto_refresh_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = autoRefresh,
                        onCheckedChange = { autoRefresh = it },
                        modifier = Modifier.testTag("auto_refresh_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = AccentEmerald,
                            uncheckedTrackColor = CardElevated
                        )
                    )
                }

                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("github_url_input"),
                    label = {
                        Text(
                            text = stringResource(R.string.github_url_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    },
                    supportingText = if (!isValidHttps && urlText.isNotBlank()) {
                        { Text(stringResource(R.string.github_url_hint), color = DangerRedBright) }
                    } else null,
                    isError = !isValidHttps && urlText.isNotBlank(),
                    maxLines = 3,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { urlText = PsxRepository.DEFAULT_GITHUB_RAW_URL },
                        modifier = Modifier.testTag("reset_github_url_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_reset_url),
                            color = BlueSky,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    TextButton(
                        onClick = onReloadBundled,
                        modifier = Modifier.testTag("reload_bundled_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_reload_json),
                            color = TextMuted,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                OutlinedButton(
                    onClick = onUploadJson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_json_button"),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, BorderSlate),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CardElevated,
                        contentColor = TextPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = stringResource(R.string.cd_upload_json),
                        modifier = Modifier.size(16.dp),
                        tint = BlueSky
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Import local psx_data.json",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndSync(urlText, autoRefresh) },
                enabled = isValidHttps || urlText.isBlank(),
                modifier = Modifier.testTag("save_sync_github_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentEmerald,
                    contentColor = Color(0xFF0B1120)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(R.string.action_save_and_sync))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close), color = TextMuted)
            }
        }
    )
}
