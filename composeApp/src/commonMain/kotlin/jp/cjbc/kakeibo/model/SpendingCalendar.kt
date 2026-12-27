package jp.cjbc.kakeibo.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number
import kotlinx.datetime.yearMonth

/** How much was spent in a day, in the steps the calendar shades days with. */
enum class SpendingLevel { NONE, LOW, MEDIUM, HIGH }

/** The least a [SpendingLevel.MEDIUM] day spends, in yen. */
const val MEDIUM_SPENDING = 3_000L

/** The least a [SpendingLevel.HIGH] day spends, in yen. */
const val HIGH_SPENDING = 8_000L

/** What was spent and received on [date]. Unlike [Day.net], incomes don't offset expenses. */
data class DayTotals(val date: LocalDate, val expense: Long, val income: Long) {
    /** The steps are fixed amounts, so that a shade means the same in every month. */
    val level: SpendingLevel
        get() = when {
            expense <= 0 -> SpendingLevel.NONE
            expense < MEDIUM_SPENDING -> SpendingLevel.LOW
            expense < HIGH_SPENDING -> SpendingLevel.MEDIUM
            else -> SpendingLevel.HIGH
        }
}

/** The totals of every day of [month] in order, including the days without [transactions]. */
fun dayTotals(transactions: List<Transaction>, month: YearMonth): List<DayTotals> {
    val byDate = transactions.filter { it.date.yearMonth == month }.groupBy { it.date }
    return (1..month.numberOfDays).map { day ->
        val date = LocalDate(month.year, month.month, day)
        val onDate = byDate[date].orEmpty()
        DayTotals(
            date,
            expense = onDate.filterIsInstance<Transaction.Expense>().sumOf { it.amount },
            income = onDate.filterIsInstance<Transaction.Income>().sumOf { it.amount },
        )
    }
}

/** The position of [month] among all months, counted from January of year 0. */
fun monthIndex(month: YearMonth): Int = month.year * 12 + month.month.number - 1

/** The month at [index], as given by [monthIndex]. */
fun monthAt(index: Int): YearMonth = YearMonth(index / 12, index % 12 + 1)

/** [days], the days of a month in order, as weeks from Sunday to Saturday; `null` is outside the month. */
fun calendarWeeks(days: List<DayTotals>): List<List<DayTotals?>> {
    val first = days.firstOrNull() ?: return emptyList()
    val blanks = first.date.dayOfWeek.isoDayNumber % 7
    return (List(blanks) { null } + days).chunked(7).map { week -> week + List(7 - week.size) { null } }
}
