package com.example.psxscanner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.psxscanner.R
import com.example.psxscanner.data.SipInput
import com.example.psxscanner.data.StockScorer
import com.example.psxscanner.ui.ScannerUiState
import com.example.psxscanner.ui.components.FooterDisclaimer
import com.example.psxscanner.ui.components.KpiCard
import com.example.psxscanner.ui.components.ScannerHeader
import com.example.psxscanner.ui.theme.AccentEmerald
import com.example.psxscanner.ui.theme.BgDeep
import com.example.psxscanner.ui.theme.BlueSky
import com.example.psxscanner.ui.theme.BorderSlate
import com.example.psxscanner.ui.theme.CardDark
import com.example.psxscanner.ui.theme.CardElevated
import com.example.psxscanner.ui.theme.TextMuted
import com.example.psxscanner.ui.theme.TextPrimary
import com.example.psxscanner.ui.theme.WarnAmberBright

@Composable
fun SipPlannerScreen(
    state: ScannerUiState,
    isWide: Boolean,
    onSyncGitHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpload: () -> Unit,
    onUpdateSip: ((SipInput) -> SipInput) -> Unit,
    modifier: Modifier = Modifier
) {
    val sip = state.sipInput
    val res = state.sipResult
    val principalShare = if (res.futureValue > 0.0) {
        (res.totalInvested / res.futureValue).toFloat().coerceIn(0f, 1f)
    } else 1f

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

        item(key = "sip_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderSlate)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = null,
                            tint = AccentEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = stringResource(R.string.sip_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }

                    Text(
                        text = stringResource(R.string.sip_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SipNumericField(
                                label = stringResource(R.string.sip_monthly_label),
                                value = sip.monthlyText,
                                onValueChange = { txt -> onUpdateSip { it.copy(monthlyText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_monthly_input"
                            )
                            SipNumericField(
                                label = stringResource(R.string.sip_years_label),
                                value = sip.yearsText,
                                onValueChange = { txt -> onUpdateSip { it.copy(yearsText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_years_input"
                            )
                            SipNumericField(
                                label = stringResource(R.string.sip_growth_label),
                                value = sip.growthText,
                                onValueChange = { txt -> onUpdateSip { it.copy(growthText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_growth_input"
                            )
                            SipNumericField(
                                label = stringResource(R.string.sip_div_label),
                                value = sip.divText,
                                onValueChange = { txt -> onUpdateSip { it.copy(divText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_div_input"
                            )
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SipNumericField(
                                label = stringResource(R.string.sip_monthly_label),
                                value = sip.monthlyText,
                                onValueChange = { txt -> onUpdateSip { it.copy(monthlyText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_monthly_input"
                            )
                            SipNumericField(
                                label = stringResource(R.string.sip_years_label),
                                value = sip.yearsText,
                                onValueChange = { txt -> onUpdateSip { it.copy(yearsText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_years_input"
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SipNumericField(
                                label = stringResource(R.string.sip_growth_label),
                                value = sip.growthText,
                                onValueChange = { txt -> onUpdateSip { it.copy(growthText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_growth_input"
                            )
                            SipNumericField(
                                label = stringResource(R.string.sip_div_label),
                                value = sip.divText,
                                onValueChange = { txt -> onUpdateSip { it.copy(divText = sanitizeNumberInput(txt)) } },
                                modifier = Modifier.weight(1f),
                                tag = "sip_div_input"
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Invested vs compounded gain split bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Invested ${(principalShare * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Text(
                                text = "Profit + Dividends ${((1f - principalShare) * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentEmerald
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(BgDeep)
                        ) {
                            if (principalShare > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(principalShare)
                                        .height(10.dp)
                                        .background(BlueSky)
                                )
                            }
                            if (1f - principalShare > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f - principalShare)
                                        .height(10.dp)
                                        .background(AccentEmerald)
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (isWide) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiCard(
                                    label = stringResource(R.string.sip_invested),
                                    value = StockScorer.fmtPkr(res.totalInvested),
                                    subtitle = "Principal contributions",
                                    modifier = Modifier.weight(1f)
                                )
                                KpiCard(
                                    label = stringResource(R.string.sip_future),
                                    value = StockScorer.fmtPkr(res.futureValue),
                                    subtitle = "Compounded estimate",
                                    valueColor = AccentEmerald,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiCard(
                                    label = stringResource(R.string.sip_profit),
                                    value = StockScorer.fmtPkr(res.profitAndDividends),
                                    subtitle = "Growth + reinvested divs",
                                    valueColor = BlueSky,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiCard(
                                    label = stringResource(R.string.sip_annual_div),
                                    value = StockScorer.fmtPkr(res.annualPassiveDiv),
                                    subtitle = "Final year payout",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            KpiCard(
                                label = stringResource(R.string.sip_invested),
                                value = StockScorer.fmtPkr(res.totalInvested),
                                subtitle = "Principal contributions",
                                modifier = Modifier.fillMaxWidth()
                            )
                            KpiCard(
                                label = stringResource(R.string.sip_future),
                                value = StockScorer.fmtPkr(res.futureValue),
                                subtitle = "Compounded estimate",
                                valueColor = AccentEmerald,
                                modifier = Modifier.fillMaxWidth()
                            )
                            KpiCard(
                                label = stringResource(R.string.sip_profit),
                                value = StockScorer.fmtPkr(res.profitAndDividends),
                                subtitle = "Growth + reinvested divs",
                                valueColor = BlueSky,
                                modifier = Modifier.fillMaxWidth()
                            )
                            KpiCard(
                                label = stringResource(R.string.sip_annual_div),
                                value = StockScorer.fmtPkr(res.annualPassiveDiv),
                                subtitle = "Final year payout",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.sip_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarnAmberBright
                    )
                }
            }
        }

        item(key = "footer") {
            FooterDisclaimer(modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun SipNumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.testTag(tag),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
}

private fun sanitizeNumberInput(input: String): String {
    return input.filter { it.isDigit() || it == '.' }.let { filtered ->
        val dotIndex = filtered.indexOf('.')
        if (dotIndex == -1) filtered
        else filtered.substring(0, dotIndex + 1) + filtered.substring(dotIndex + 1).replace(".", "")
    }
}
