package com.roniapps.paybacktracker.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.components.MerchantAvatar
import com.roniapps.paybacktracker.ui.components.StatusPill
import com.roniapps.paybacktracker.ui.components.pressScale
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle
import kotlin.math.abs

@Composable
fun MinimalCardView(
    entries: List<TrackerEntry>,
    todayStartEpochMs: Long,
    settings: AppSettings,
    onCardClick: (TrackerEntry) -> Unit,
    onQuickMarkReceived: (TrackerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useGrid = maxWidth >= 600.dp
        if (useGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                gridItems(
                    items = entries,
                    key = { it.id },
                    contentType = { "entry_card" }
                ) { entry ->
                    EntryCard(
                        entry = entry,
                        todayStartEpochMs = todayStartEpochMs,
                        settings = settings,
                        onCardClick = onCardClick,
                        onQuickMarkReceived = onQuickMarkReceived
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(
                    items = entries,
                    key = { it.id },
                    contentType = { "entry_card" }
                ) { entry ->
                    EntryCard(
                        entry = entry,
                        todayStartEpochMs = todayStartEpochMs,
                        settings = settings,
                        onCardClick = onCardClick,
                        onQuickMarkReceived = onQuickMarkReceived
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryCard(
    entry: TrackerEntry,
    todayStartEpochMs: Long,
    settings: AppSettings,
    onCardClick: (TrackerEntry) -> Unit,
    onQuickMarkReceived: (TrackerEntry) -> Unit
) {
    val effectiveStatus = entry.effectiveStatusAtDayStart(todayStartEpochMs)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, 0.98f)
            .clickable(interactionSource = interaction, indication = null) { onCardClick(entry) },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    MerchantAvatar(name = entry.platformOrPerson, type = entry.type, size = 40.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = entry.platformOrPerson,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = entry.formattedId,
                                style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = buildString {
                                append(entry.type.label)
                                if (entry.category.isNotBlank()) {
                                    append(" · ")
                                    append(entry.category)
                                }
                                append(" · ")
                                append(Formatters.formatShortDate(entry.entryDate))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(status = effectiveStatus)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = Formatters.formatAmount(entry.expectedAmount, settings.currencySymbol),
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumberStyle).copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val detailLine = buildString {
                        val actual = entry.actualAmount
                        if (actual != null) {
                            append("Received ")
                            append(Formatters.formatAmount(actual, settings.currencySymbol))
                            val v = entry.variance
                            if (v != null && abs(v) >= 0.005) {
                                append(" · ")
                                append(if (v > 0) "Short " else "Over ")
                                append(Formatters.formatAmount(abs(v), settings.currencySymbol))
                            }
                        } else if (entry.dueDate != null) {
                            append("Due ")
                            append(Formatters.formatShortDate(entry.dueDate))
                        }
                    }
                    if (detailLine.isNotEmpty()) {
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (effectiveStatus.isOpen) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onQuickMarkReceived(entry) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Received",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            val metaParts = buildList {
                if (settings.showFinancialAccounts && !entry.receiveInAccount.isNullOrBlank()) {
                    add(entry.receiveInAccount)
                }
                if (settings.showReferenceId && !entry.referenceId.isNullOrBlank()) {
                    add("Ref: ${entry.referenceId}")
                }
                if (settings.showSupportId && !entry.supportId.isNullOrBlank()) {
                    add("Ticket: ${entry.supportId}")
                }
                if (settings.showExpiryDate && entry.expiryDate != null) {
                    add("Exp: ${Formatters.formatShortDate(entry.expiryDate)}")
                }
            }
            val showAttachmentBadge = settings.showAttachments && !entry.attachmentPath.isNullOrBlank()
            if (metaParts.isNotEmpty() || showAttachmentBadge) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (showAttachmentBadge) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = AppIcons.Paperclip,
                            contentDescription = "Proof attached",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
