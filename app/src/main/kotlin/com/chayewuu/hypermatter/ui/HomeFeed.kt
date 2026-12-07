package com.chayewuu.hypermatter.ui

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import com.chayewuu.hypermatter.data.CountdownEvent
import com.chayewuu.hypermatter.data.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate

internal class HomeFeed(
    val upcoming: List<CountdownEvent>,
    val past: List<CountdownEvent>,
) {
    fun forCategory(category: String?): HomeFeed = if (category == null) this else HomeFeed(
        upcoming.filter { it.category == category },
        past.filter { it.category == category },
    )
}

/** Prepare the list once per data/day change, not on the first visible frame of Home. */
@Composable
internal fun rememberHomeFeed(
    events: StateFlow<List<CountdownEvent>>,
    pagerState: PagerState,
): State<HomeFeed?> = produceState<HomeFeed?>(null, events, pagerState) {
    val date = snapshotFlow { pagerState.currentPage == 0 }
        .map { DateUtils.today() }
        .distinctUntilChanged()
    events.combine(date) { items, today -> items to today }.collectLatest { (items, today) ->
        value = withContext(Dispatchers.Default) { buildHomeFeed(items, today) }
    }
}

internal suspend fun buildHomeFeed(events: List<CountdownEvent>, today: LocalDate): HomeFeed {
    val context = currentCoroutineContext()
    val upcoming = mutableListOf<Pair<CountdownEvent, Long>>()
    val past = mutableListOf<CountdownEvent>()
    val todayEpochDay = today.toEpochDay()
    for (event in events) {
        context.ensureActive()
        val isPast = !DateUtils.isRecurring(event) && (event.isPast ?: (event.epochDay < todayEpochDay))
        if (isPast) {
            past += event
        } else {
            // Compute the recurrence key once per event, not in the sort comparator.
            upcoming += event to DateUtils.effectiveDate(event, today).toEpochDay()
        }
    }
    return HomeFeed(
        upcoming = upcoming.sortedBy { it.second }.map { it.first },
        past = past.sortedByDescending { it.epochDay },
    )
}
