package com.gardeningapp.ui.todo

import kotlinx.datetime.Month

/** A heading of the To do list and the lines under it. */
data class TodoSection(val heading: TodoHeading, val lines: List<TodoLine>)

sealed interface TodoHeading {
    data object Today : TodoHeading

    data object Earlier : TodoHeading

    data object ThisWeek : TodoHeading

    data object NextWeek : TodoHeading

    data class LaterThisMonth(val month: Month) : TodoHeading

    data class LaterMonth(val month: Month) : TodoHeading

    data class Year(val year: Int) : TodoHeading
}
