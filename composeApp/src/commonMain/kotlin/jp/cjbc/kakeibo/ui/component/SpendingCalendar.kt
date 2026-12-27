package jp.cjbc.kakeibo.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import jp.cjbc.kakeibo.model.DayTotals
import jp.cjbc.kakeibo.model.SpendingLevel
import jp.cjbc.kakeibo.model.calendarWeeks
import jp.cjbc.kakeibo.model.monthAt
import jp.cjbc.kakeibo.model.monthIndex
import jp.cjbc.kakeibo.resources.Res
import jp.cjbc.kakeibo.resources.expense
import jp.cjbc.kakeibo.resources.history_calendar_day
import jp.cjbc.kakeibo.resources.history_next_month
import jp.cjbc.kakeibo.resources.history_previous_month
import jp.cjbc.kakeibo.resources.income
import jp.cjbc.kakeibo.resources.weekday_names
import jp.cjbc.kakeibo.ui.icon.AppIcons
import jp.cjbc.kakeibo.ui.theme.AppShapes
import jp.cjbc.kakeibo.ui.theme.AppTheme
import jp.cjbc.kakeibo.util.formatAmount
import jp.cjbc.kakeibo.util.formatLongDate
import jp.cjbc.kakeibo.util.formatYearMonth
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

private val CellShape = RoundedCornerShape(8.dp)
private val CellGap = 2.dp

/** The months the calendar can go through: the years 0 to 9999. */
private const val MONTHS = 10_000 * 12

/** The page of the calendar that shows [month] first. */
@Composable
internal fun rememberMonthPagerState(month: YearMonth): PagerState =
    rememberPagerState(initialPage = monthIndex(month)) { MONTHS }

/** Slides the calendar to [month]. */
internal suspend fun PagerState.animateToMonth(month: YearMonth) = animateScrollToPage(monthIndex(month))

/**
 * A month as a card: its totals, and a grid of its days showing what was spent on each, shaded by
 * how much that is, with any income under it. Swiping the grid goes to another month. The month
 * shown is always [pager]'s, which reports it to [onMonthChange]; [days] gives any month's days.
 */
@Composable
internal fun SpendingCalendar(
    pager: PagerState,
    days: (YearMonth) -> List<DayTotals>,
    today: LocalDate,
    selected: LocalDate?,
    onSelect: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    val month = monthAt(pager.currentPage)
    val totals = days(month)
    val currentOnMonthChange by rememberUpdatedState(onMonthChange)
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.collect { currentOnMonthChange(monthAt(it)) }
    }

    // From the target, so that quick taps each go a month further.
    fun turn(months: Int) {
        scope.launch { pager.animateScrollToPage(pager.targetPage + months) }
    }

    Column(
        Modifier.fillMaxWidth().background(colors.surface, AppShapes.Card).padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(CellGap),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AppIconButton(AppIcons.ChevronLeft, stringResource(Res.string.history_previous_month)) { turn(-1) }
            Text(formatYearMonth(month), style = AppTheme.type.month, maxLines = 1)
            AppIconButton(AppIcons.ChevronRight, stringResource(Res.string.history_next_month)) { turn(1) }
            Column(Modifier.weight(1f).padding(end = 8.dp), horizontalAlignment = Alignment.End) {
                MonthTotal(stringResource(Res.string.expense), totals.sumOf { it.expense }, colors.onSurface)
                MonthTotal(stringResource(Res.string.income), totals.sumOf { it.income }, colors.positive)
            }
        }
        Row(Modifier.fillMaxWidth()) {
            // The names start on Monday, the calendar's weeks on Sunday.
            val names = stringArrayResource(Res.array.weekday_names)
            (names.takeLast(1) + names.dropLast(1)).forEach {
                Text(it, Modifier.weight(1f), style = AppTheme.type.badge, color = colors.onSurfaceMuted, textAlign = TextAlign.Center)
            }
        }
        // Months take four to six weeks.
        HorizontalPager(pager, Modifier.fillMaxWidth().animateContentSize(), verticalAlignment = Alignment.Top) { page ->
            MonthGrid(days(monthAt(page)), today, selected, onSelect)
        }
    }
}

@Composable
private fun MonthGrid(days: List<DayTotals>, today: LocalDate, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CellGap)) {
        calendarWeeks(days).forEach { week ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(CellGap),
            ) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(
                            day,
                            isToday = day.date == today,
                            isFuture = day.date > today,
                            isSelected = day.date == selected,
                            onClick = { onSelect(day.date) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthTotal(label: String, amount: Long, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.alignByBaseline(), style = AppTheme.type.caption, color = AppTheme.colors.onSurfaceMuted, maxLines = 1)
        Text(
            formatAmount(amount),
            Modifier.alignByBaseline(),
            style = AppTheme.type.labelBold.merge(AppTheme.type.numeric).copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
            color = color,
            maxLines = 1,
        )
    }
}

/** A day: its number, in a filled pill today, what was spent, and what was received if anything. */
@Composable
private fun DayCell(
    day: DayTotals,
    isToday: Boolean,
    isFuture: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val description = stringResource(
        Res.string.history_calendar_day,
        formatLongDate(day.date),
        formatAmount(day.expense),
        formatAmount(day.income),
    )
    Box(
        modifier
            .heightIn(min = 52.dp)
            .clip(CellShape)
            .background(
                when (day.level) {
                    SpendingLevel.NONE -> Color.Transparent
                    SpendingLevel.LOW -> colors.spendingLow
                    SpendingLevel.MEDIUM -> colors.spendingMedium
                    SpendingLevel.HIGH -> colors.spendingHigh
                },
            )
            .let { if (isSelected) it.border(2.dp, colors.onSurface, CellShape) else it }
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { selected = isSelected },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 3.dp)
                .clearAndSetSemantics { contentDescription = description },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                day.date.day.toString(),
                Modifier
                    .background(if (isToday) colors.onSurface else Color.Transparent, AppShapes.Pill)
                    .padding(horizontal = 5.dp),
                style = AppTheme.type.caption.copy(
                    lineHeight = 16.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                ),
                color = when {
                    isToday -> colors.onFill
                    isFuture && day.level == SpendingLevel.NONE -> colors.onSurfaceMuted
                    else -> colors.onSurface
                },
            )
            if (day.expense > 0) CellAmount(formatAmount(day.expense), colors.onSurface)
            if (day.income > 0) {
                // On its own background, as the income color is hard to read on the darker shades.
                CellAmount(
                    formatAmount(day.income, signed = true),
                    colors.onInfoContainer,
                    Modifier.background(colors.infoContainer, RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

@Composable
private fun CellAmount(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.shrinkToWidth(),
        style = AppTheme.type.badge.merge(AppTheme.type.numeric)
            .copy(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold),
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

/** Scales the content down when it is wider than the space it has, so that no digit is cut off. */
private fun Modifier.shrinkToWidth(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val width = minOf(placeable.width, constraints.maxWidth)
    val scale = if (placeable.width == 0) 1f else width.toFloat() / placeable.width
    layout(width, placeable.height) {
        placeable.placeWithLayer((width - placeable.width) / 2, 0) {
            scaleX = scale
            scaleY = scale
        }
    }
}
