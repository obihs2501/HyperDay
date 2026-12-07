package com.chayewuu.hypermatter.ui

import com.chayewuu.hypermatter.data.CountdownEvent
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFeedTest {
    private val today = LocalDate.of(2026, 12, 7)

    @Test fun homeFeedKeepsRecurringEventsActiveAndSortsByNextOccurrence() = runBlocking {
        val oldAnchor = CountdownEvent("daily", "Daily", today.minusYears(1).toEpochDay(), repeatType = 1)
        val soon = CountdownEvent("soon", "Soon", today.plusDays(2).toEpochDay(), category = "work")
        val later = CountdownEvent("later", "Later", today.plusDays(10).toEpochDay())
        val old = CountdownEvent("old", "Old", today.minusDays(4).toEpochDay(), category = "work")
        val recent = CountdownEvent("recent", "Recent", today.minusDays(1).toEpochDay())
        val feed = buildHomeFeed(listOf(later, old, soon, recent, oldAnchor), today)

        assertEquals(listOf(oldAnchor, soon, later), feed.upcoming)
        assertEquals(listOf(recent, old), feed.past)
        assertEquals(listOf(soon), feed.forCategory("work").upcoming)
        assertEquals(listOf(old), feed.forCategory("work").past)
    }

    @Test fun homeFeedHonorsStoredDirectionForOneOffEvents() = runBlocking {
        val date = today.toEpochDay()
        val forcedFuture = CountdownEvent("future", "Future", date - 1, isPast = false)
        val forcedPast = CountdownEvent("past", "Past", date + 1, isPast = true)
        val feed = buildHomeFeed(listOf(forcedPast, forcedFuture), today)

        assertEquals(listOf(forcedFuture), feed.upcoming)
        assertEquals(listOf(forcedPast), feed.past)
    }
}
