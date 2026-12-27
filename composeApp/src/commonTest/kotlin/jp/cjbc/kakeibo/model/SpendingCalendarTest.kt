package jp.cjbc.kakeibo.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

private val FUND = FundId("food")

private fun expense(date: String, amount: Long) =
    Transaction.Expense(TransactionId("$date-$amount"), LocalDate.parse(date), amount, CategoryId("food"), "", FUND, null)

private fun income(date: String, amount: Long) = Transaction.Income(
    TransactionId("$date-$amount"), LocalDate.parse(date), amount, CategoryId("salary"), "",
    YearMonth(2027, 1), listOf(Allocation(FUND, amount)),
)

class SpendingCalendarTest {
    private val december = YearMonth(2026, 12)

    @Test
    fun everyDayOfTheMonthHasTotals() {
        val days = dayTotals(listOf(expense("2026-12-26", 640)), december)
        assertEquals((1..31).toList(), days.map { it.date.day })
        assertEquals(listOf(26), days.filter { it.expense > 0 }.map { it.date.day })
    }

    @Test
    fun incomesDoNotOffsetExpenses() {
        val transactions = listOf(expense("2026-12-25", 1_200), income("2026-12-25", 280_000), expense("2026-12-25", 2_980))
        assertEquals(DayTotals(LocalDate(2026, 12, 25), 4_180, 280_000), dayTotals(transactions, december)[24])
    }

    @Test
    fun otherMonthsAreLeftOut() {
        val transactions = listOf(expense("2026-11-30", 100), expense("2027-01-01", 100), expense("2025-12-05", 100))
        assertEquals(0L, dayTotals(transactions, december).sumOf { it.expense })
    }

    @Test
    fun levelsChangeAtTheirLeastAmounts() {
        fun level(expense: Long) = DayTotals(LocalDate(2026, 12, 1), expense, income = 0).level
        assertEquals(SpendingLevel.NONE, level(0))
        assertEquals(SpendingLevel.LOW, level(1))
        assertEquals(SpendingLevel.LOW, level(2_999))
        assertEquals(SpendingLevel.MEDIUM, level(3_000))
        assertEquals(SpendingLevel.MEDIUM, level(7_999))
        assertEquals(SpendingLevel.HIGH, level(8_000))
    }

    private fun weeks(month: YearMonth) = calendarWeeks(dayTotals(emptyList(), month)).map { week -> week.map { it?.date?.day } }

    @Test
    fun weeksStartOnSunday() {
        // 2026-12-01 is a Tuesday.
        val weeks = weeks(december)
        assertEquals(listOf(null, null, 1, 2, 3, 4, 5), weeks.first())
        assertEquals(listOf(27, 28, 29, 30, 31, null, null), weeks.last())
        assertEquals(5, weeks.size)
    }

    @Test
    fun aMonthStartingOnSundayHasNoBlanksBeforeIt() {
        // February 2026 is exactly four weeks from a Sunday.
        assertEquals((1..28).chunked(7), weeks(YearMonth(2026, 2)))
    }

    @Test
    fun aMonthCanSpanSixWeeks() {
        // 2026-08-01 is a Saturday.
        val weeks = weeks(YearMonth(2026, 8))
        assertEquals(6, weeks.size)
        assertEquals(listOf(null, null, null, null, null, null, 1), weeks.first())
    }

    @Test
    fun monthIndicesAreConsecutiveAcrossYears() {
        val index = monthIndex(december)
        assertEquals(december, monthAt(index))
        assertEquals(YearMonth(2027, 1), monthAt(index + 1))
        assertEquals(YearMonth(2026, 11), monthAt(index - 1))
    }
}
