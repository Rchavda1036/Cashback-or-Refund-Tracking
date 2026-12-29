package com.roniapps.paybacktracker.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.roniapps.paybacktracker.domain.model.AppSettings
import com.roniapps.paybacktracker.domain.model.SortColumn
import com.roniapps.paybacktracker.domain.model.SortDirection
import com.roniapps.paybacktracker.domain.model.TrackerEntry
import com.roniapps.paybacktracker.ui.components.AppIcons
import com.roniapps.paybacktracker.ui.components.Formatters
import com.roniapps.paybacktracker.ui.components.StatusPill
import com.roniapps.paybacktracker.ui.theme.TabularNumberStyle
import kotlin.math.abs

private data class TableColumnSpec(
    val column: SortColumn,
    val width: Dp,
    val alignEnd: Boolean = false
)

/**
 * Responsive, virtualized compact table view tuned for 60/120fps across 10,000+ entries:
 * - Sticky header row & sticky first column (widens automatically on tablets/landscape)
 * - Single shared horizontal ScrollState across header and visible LazyColumn rows
 * - Precomputed day-start millis avoids per-row date allocations during scroll
 */
@Composable
fun CompactTableView(
    entries: List<TrackerEntry>,
    todayStartEpochMs: Long,
    settings: AppSettings,
    sortColumn: SortColumn,
    sortDirection: SortDirection,
    onSortClick: (SortColumn) -> Unit,
    onRowClick: (TrackerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalScrollState = rememberScrollState()
    val dividerColor = MaterialTheme.colorScheme.outlineVariant

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val isWide = maxWidth >= 600.dp
        val stickyColWidth = if (isWide) 208.dp else 148.dp
        val rowHeight = if (isWide) 52.dp else 50.dp

        val secondaryColumns = remember(
            settings.showFinancialAccounts,
            settings.showReferenceId,
            settings.showSupportId,
            settings.showExpiryDate,
            isWide
        ) {
            val scale = if (isWide) 1.15f else 1f
            fun w(base: Int): Dp = (base * scale).dp
            buildList {
                add(TableColumnSpec(SortColumn.STATUS, w(108)))
                add(TableColumnSpec(SortColumn.EXPECTED, w(96), alignEnd = true))
                add(TableColumnSpec(SortColumn.ACTUAL, w(92), alignEnd = true))
                add(TableColumnSpec(SortColumn.VARIANCE, w(86), alignEnd = true))
                add(TableColumnSpec(SortColumn.TYPE, w(104)))
                if (settings.showFinancialAccounts) {
                    add(TableColumnSpec(SortColumn.ACCOUNT, w(138)))
                }
                add(TableColumnSpec(SortColumn.CATEGORY, w(102)))
                if (settings.showReferenceId) {
                    add(TableColumnSpec(SortColumn.REFERENCE_ID, w(126)))
                }
                if (settings.showSupportId) {
                    add(TableColumnSpec(SortColumn.SUPPORT_ID, w(118)))
                }
                add(TableColumnSpec(SortColumn.ENTRY_DATE, w(88)))
                add(TableColumnSpec(SortColumn.DUE_DATE, w(88)))
                add(TableColumnSpec(SortColumn.RECEIVED_DATE, w(96)))
                if (settings.showExpiryDate) {
                    add(TableColumnSpec(SortColumn.EXPIRY_DATE, w(92)))
                }
                add(TableColumnSpec(SortColumn.ID, w(64), alignEnd = true))
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(MaterialTheme.colorScheme.background),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderCell(
                    label = SortColumn.PLATFORM.label,
                    width = stickyColWidth,
                    isSorted = sortColumn == SortColumn.PLATFORM,
                    direction = sortDirection,
                    alignEnd = false,
                    onClick = { onSortClick(SortColumn.PLATFORM) },
                    modifier = Modifier.drawBehind {
                        drawLine(
                            color = dividerColor,
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(horizontalScrollState),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    secondaryColumns.forEach { spec ->
                        HeaderCell(
                            label = spec.column.label,
                            width = spec.width,
                            isSorted = sortColumn == spec.column,
                            direction = sortDirection,
                            alignEnd = spec.alignEnd,
                            onClick = { onSortClick(spec.column) }
                        )
                    }
                }
            }
            HorizontalDivider(color = dividerColor, thickness = 1.dp)

            // Virtualized rows
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                items(
                    items = entries,
                    key = { it.id },
                    contentType = { "entry_row" }
                ) { entry ->
                    val effectiveStatus = entry.effectiveStatusAtDayStart(todayStartEpochMs)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(rowHeight)
                            .clickable { onRowClick(entry) }
                            .background(MaterialTheme.colorScheme.surface),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .width(stickyColWidth)
                                .height(rowHeight)
                                .drawBehind {
                                    drawLine(
                                        color = dividerColor,
                                        start = Offset(size.width, 0f),
                                        end = Offset(size.width, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = entry.platformOrPerson,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.formattedId,
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumberStyle),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (settings.showAttachments && !entry.attachmentPath.isNullOrBlank()) {
                                    Icon(
                                        imageVector = AppIcons.Paperclip,
                                        contentDescription = "Has attachment",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(horizontalScrollState),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            secondaryColumns.forEach { spec ->
                                Box(
                                    modifier = Modifier
                                        .width(spec.width)
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = if (spec.alignEnd) Alignment.CenterEnd else Alignment.CenterStart
                                ) {
                                    when (spec.column) {
                                        SortColumn.STATUS -> StatusPill(status = effectiveStatus, compact = true)
                                        SortColumn.EXPECTED -> MoneyCell(
                                            text = Formatters.formatAmount(entry.expectedAmount, settings.currencySymbol),
                                            bold = true
                                        )
                                        SortColumn.ACTUAL -> MoneyCell(
                                            text = entry.actualAmount?.let {
                                                Formatters.formatAmount(it, settings.currencySymbol)
                                            } ?: "—",
                                            muted = entry.actualAmount == null
                                        )
                                        SortColumn.VARIANCE -> {
                                            val v = entry.variance
                                            val label = when {
                                                v == null -> "—"
                                                abs(v) < 0.005 -> "0"
                                                else -> Formatters.formatAmount(v, settings.currencySymbol)
                                            }
                                            MoneyCell(
                                                text = label,
                                                muted = v == null || abs(v) < 0.005
                                            )
                                        }
                                        SortColumn.TYPE -> TextCell(entry.type.label)
                                        SortColumn.ACCOUNT -> TextCell(entry.receiveInAccount ?: "—", muted = entry.receiveInAccount.isNullOrBlank())
                                        SortColumn.CATEGORY -> TextCell(entry.category.ifBlank { "—" }, muted = entry.category.isBlank())
                                        SortColumn.REFERENCE_ID -> TextCell(entry.referenceId ?: "—", muted = entry.referenceId.isNullOrBlank(), tabular = true)
                                        SortColumn.SUPPORT_ID -> TextCell(entry.supportId ?: "—", muted = entry.supportId.isNullOrBlank(), tabular = true)
                                        SortColumn.ENTRY_DATE -> TextCell(Formatters.formatShortDate(entry.entryDate), tabular = true)
                                        SortColumn.DUE_DATE -> TextCell(Formatters.formatShortDate(entry.dueDate), muted = entry.dueDate == null, tabular = true)
                                        SortColumn.RECEIVED_DATE -> TextCell(Formatters.formatShortDate(entry.receivedDate), muted = entry.receivedDate == null, tabular = true)
                                        SortColumn.EXPIRY_DATE -> TextCell(Formatters.formatShortDate(entry.expiryDate), muted = entry.expiryDate == null, tabular = true)
                                        SortColumn.ID -> TextCell(entry.formattedId, muted = true, tabular = true)
                                        SortColumn.PLATFORM -> Unit
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = dividerColor.copy(alpha = 0.65f), thickness = 0.75.dp)
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(
    label: String,
    width: Dp,
    isSorted: Boolean,
    direction: SortDirection,
    alignEnd: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .width(width)
            .height(40.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = if (alignEnd) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSorted) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (isSorted) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
            textAlign = if (alignEnd) TextAlign.End else TextAlign.Start
        )
        if (isSorted) {
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = if (direction == SortDirection.ASC) AppIcons.ChevronUp else AppIcons.ChevronDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun MoneyCell(
    text: String,
    bold: Boolean = false,
    muted: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.merge(TabularNumberStyle).copy(
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        ),
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun TextCell(
    text: String,
    muted: Boolean = false,
    tabular: Boolean = false
) {
    val base = MaterialTheme.typography.bodySmall
    Text(
        text = text,
        style = if (tabular) base.merge(TabularNumberStyle) else base,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
