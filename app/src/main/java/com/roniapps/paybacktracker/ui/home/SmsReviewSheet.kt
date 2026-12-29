package com.roniapps.paybacktracker.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.model.MatchConfidence
import com.roniapps.paybacktracker.domain.model.SmsMatchCandidate
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.theme.LocalIsDarkTheme
import com.roniapps.paybacktracker.ui.theme.StatusColors
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle

/**
 * Human-in-the-loop review sheet for on-device SMS match candidates.
 * Displays only extracted signals — raw SMS content is never permanently stored.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsReviewSheet(
    matches: List<SmsMatchCandidate>,
    currencySymbol: String,
    onMarkReceived: (SmsMatchCandidate) -> Unit,
    onEditFirst: (SmsMatchCandidate) -> Unit,
    onIgnore: (SmsMatchCandidate) -> Unit,
    onDismiss: () -> Unit
) {
    val current = matches.firstOrNull() ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDark = LocalIsDarkTheme.current

    val badgePalette = when (current.confidence) {
        MatchConfidence.HIGH -> if (isDark) StatusColors.receivedDark else StatusColors.receivedLight
        MatchConfidence.MEDIUM -> if (isDark) StatusColors.processingDark else StatusColors.processingLight
        MatchConfidence.LOW -> if (isDark) StatusColors.disputedDark else StatusColors.disputedLight
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.SmsCheck,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Possible Match Found",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = "1 of ${matches.size}",
                    style = MaterialTheme.typography.labelMedium.merge(TabularNumberStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(badgePalette.bg)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = current.reasonBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = badgePalette.fg
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "${current.entry.formattedId} · ${current.entry.platformOrPerson}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Expected: ${Formatters.formatAmount(current.entry.expectedAmount, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    SignalRow(
                        label = "Detected Amount",
                        value = current.extractedAmount?.let {
                            Formatters.formatAmount(it, currencySymbol)
                        } ?: "Not detected"
                    )
                    SignalRow(
                        label = "Matched Ref / PNR",
                        value = current.matchedReferenceId ?: "—"
                    )
                    SignalRow(
                        label = "Masked Account",
                        value = current.maskedAccountEnding?.let { "••••$it" } ?: "—"
                    )
                    SignalRow(
                        label = "Message Date",
                        value = Formatters.formatFullDate(current.messageTimestampMs)
                    )
                    SignalRow(
                        label = "Suggested Status",
                        value = current.suggestedStatus.label
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Matched strictly on your device. Raw SMS text is never stored.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onMarkReceived(current) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Mark as ${current.suggestedStatus.label}")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = { onIgnore(current) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Ignore")
                }
                OutlinedButton(
                    onClick = { onEditFirst(current) },
                    modifier = Modifier.weight(1.3f)
                ) {
                    Text("Edit First")
                }
            }
        }
    }
}

@Composable
private fun SignalRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
