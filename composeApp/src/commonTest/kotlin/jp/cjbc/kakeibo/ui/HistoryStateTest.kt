package jp.cjbc.kakeibo.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

class HistoryStateTest {
    private val today = LocalDate(2026, 12, 26)
    private val december = YearMonth(2026, 12)
    private val november = YearMonth(2026, 11)

    private fun state(month: YearMonth? = null) = HistoryState(month) { today }

    @Test
    fun opensOnTodayInTheCalendar() {
        val state = state()
        assertFalse(state.showsList)
        assertEquals(december, state.calendarMonth)
        assertEquals(today, state.selectedDay)
        assertNull(state.filter.month)
    }

    @Test
    fun anotherMonthShowsAllItsDaysUntilOneIsSelected() {
        val state = state()
        state.showMonth(november)
        assertNull(state.selectedDay)
        state.showMonth(december)
        assertEquals(today, state.selectedDay)
    }

    @Test
    fun selectingTheSelectedDayGoesBackToTheWholeMonth() {
        val state = state()
        state.toggleDay(LocalDate(2026, 12, 5))
        assertEquals(LocalDate(2026, 12, 5), state.selectedDay)
        state.toggleDay(LocalDate(2026, 12, 5))
        assertNull(state.selectedDay)
    }

    @Test
    fun searchingUsesTheListAndEndingItGoesBack() {
        val state = state()
        state.toggleSearch()
        assertTrue(state.showsList)
        state.filter = state.filter.copy(query = "cafe")
        state.toggleSearch()
        assertFalse(state.showsList)
        assertEquals("", state.filter.query)
    }

    @Test
    fun aListLimitedToAMonthFollowsTheCalendar() {
        val limited = state(december)
        limited.showMonth(november)
        assertEquals(november, limited.filter.month)

        val unlimited = state()
        unlimited.showMonth(november)
        assertNull(unlimited.filter.month)
    }

    @Test
    fun goesBackToTodayFromAnotherDayOrMonth() {
        val state = state()
        assertTrue(state.isOnToday)
        state.toggleDay(LocalDate(2026, 12, 5))
        assertFalse(state.isOnToday)
        state.showToday()
        assertTrue(state.isOnToday)

        state.showMonth(november)
        assertFalse(state.isOnToday)
        state.showToday()
        assertEquals(december, state.calendarMonth)
        assertTrue(state.isOnToday)
    }
}
