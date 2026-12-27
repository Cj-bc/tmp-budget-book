package jp.cjbc.kakeibo.ui

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import jp.cjbc.kakeibo.model.HistoryFilter
import jp.cjbc.kakeibo.model.today
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.yearMonth

/**
 * What the history shows. Its [Route.History] holds it, so that it is kept while a record is
 * edited over the history. Opening on [month] limits the list to it.
 */
@Stable
class HistoryState(month: YearMonth?, private val currentDate: () -> LocalDate = ::today) {
    /** The filter's month limits only the list; the calendar always shows [calendarMonth]. */
    var filter by mutableStateOf(HistoryFilter(month = month))

    var searching by mutableStateOf(false)
        private set

    /** Whether the list was picked over the calendar. */
    var prefersList by mutableStateOf(false)

    var calendarMonth by mutableStateOf(month ?: currentDate().yearMonth)
        private set

    /** The day whose records the calendar shows, or `null` for the whole month's. */
    var selectedDay by mutableStateOf(initialDay(calendarMonth))
        private set

    /** Whether the calendar has today selected, as it opens. */
    val isOnToday: Boolean get() = selectedDay == currentDate()

    /** Searching goes through every month, so it uses the list. */
    val showsList: Boolean get() = prefersList || searching

    fun toggleSearch() {
        searching = !searching
        if (!searching) filter = filter.copy(query = "")
    }

    fun clearFilters() {
        filter = HistoryFilter()
        searching = false
    }

    /** Shows [month] in the calendar, and in the list too if that is limited to a month. */
    fun showMonth(month: YearMonth) {
        calendarMonth = month
        if (filter.month != null) filter = filter.copy(month = month)
        selectedDay = initialDay(month)
    }

    fun showToday() = showMonth(currentDate().yearMonth)

    /** Selects [date], or the whole month if it is selected already. */
    fun toggleDay(date: LocalDate) {
        selectedDay = date.takeIf { it != selectedDay }
    }

    private fun initialDay(month: YearMonth): LocalDate? = currentDate().takeIf { it.yearMonth == month }
}
