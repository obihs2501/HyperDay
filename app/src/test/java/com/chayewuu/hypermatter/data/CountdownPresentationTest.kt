package com.chayewuu.hypermatter.data

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountdownPresentationTest {
    private val now = LocalDate.of(2026, 12, 7)
    private fun event(date: LocalDate) = CountdownEvent("test", "test", date.toEpochDay())

    @Test fun unitsCycleOnlyThroughAvailableOptions() {
        val fullMonth = CountdownSpan(now.plusMonths(1), now)
        assertEquals(CountdownUnit.WEEKS, fullMonth.nextUnit(CountdownUnit.DAYS))
        assertEquals(CountdownUnit.MONTHS, fullMonth.nextUnit(CountdownUnit.WEEKS))
        assertEquals(CountdownUnit.DAYS, fullMonth.nextUnit(CountdownUnit.MONTHS))

        val shortMonth = CountdownSpan(now.plusDays(25), now)
        assertEquals(listOf(CountdownUnit.DAYS, CountdownUnit.WEEKS), shortMonth.availableUnits)
        assertEquals("3周4天", shortMonth.format(CountdownUnit.WEEKS))
        assertEquals("25", shortMonth.format(CountdownUnit.MONTHS))
        assertEquals(CountdownUnit.WEEKS, shortMonth.nextUnit(CountdownUnit.DAYS))
        assertEquals(CountdownUnit.DAYS, shortMonth.nextUnit(CountdownUnit.WEEKS))
        assertEquals(CountdownUnit.WEEKS, shortMonth.nextUnit(CountdownUnit.MONTHS))
    }

    @Test fun weekBoundaryIsIdenticalInBothDirections() {
        for (sign in listOf(-1L, 1L)) {
            val sixDays = CountdownSpan(now.plusDays(6 * sign), now)
            assertEquals(listOf(CountdownUnit.DAYS), sixDays.availableUnits)
            assertNull(sixDays.nextUnit(CountdownUnit.DAYS))
            assertEquals("6", sixDays.format(CountdownUnit.WEEKS))

            val sevenDays = CountdownSpan(now.plusDays(7 * sign), now)
            assertEquals(CountdownUnit.WEEKS, sevenDays.nextUnit(CountdownUnit.DAYS))
            assertEquals("1周0天", sevenDays.format(CountdownUnit.WEEKS))
        }
    }

    @Test fun sameTargetHasDaysWeeksAndCalendarMonths() {
        val event = event(LocalDate.of(2027, 11, 4))
        assertEquals("332", DateUtils.countdownValue(event, CountdownUnit.DAYS, now))
        assertEquals("47周3天", DateUtils.countdownValue(event, CountdownUnit.WEEKS, now))
        assertEquals("10个月28天", DateUtils.countdownValue(event, CountdownUnit.MONTHS, now))
    }

    @Test fun todayDoesNotCreateNegativeParts() {
        val event = event(now)
        assertEquals("0", DateUtils.countdownValue(event, CountdownUnit.DAYS, now))
        assertEquals("0", DateUtils.countdownValue(event, CountdownUnit.WEEKS, now))
        assertEquals("0", DateUtils.countdownValue(event, CountdownUnit.MONTHS, now))
        assertNull(CountdownSpan(now, now).nextUnit(CountdownUnit.DAYS))
    }

    @Test fun pastSpanUsesPositiveMagnitude() {
        val event = event(now.minusDays(15))
        assertEquals("2周1天", DateUtils.countdownValue(event, CountdownUnit.WEEKS, now))
    }

    @Test fun monthsAreNotApproximatedAsThirtyDays() {
        val start = LocalDate.of(2025, 1, 31)
        val beforeBoundary = CountdownSpan(LocalDate.of(2025, 2, 28), start)
        assertEquals(listOf(CountdownUnit.DAYS, CountdownUnit.WEEKS), beforeBoundary.availableUnits)
        val afterBoundary = CountdownSpan(LocalDate.of(2025, 3, 1), start)
        assertEquals(CountdownUnit.entries, afterBoundary.availableUnits)
        assertEquals("1个月1天", afterBoundary.format(CountdownUnit.MONTHS))
        val february = LocalDate.of(2025, 2, 1)
        val fullShortMonth = CountdownSpan(february.plusMonths(1), february)
        assertEquals(28L, fullShortMonth.days)
        assertEquals("1个月0天", fullShortMonth.format(CountdownUnit.MONTHS))
    }

    @Test fun monthTotalsDoNotTurnIntoYears() {
        val event = event(LocalDate.of(2028, 1, 8))
        assertEquals("13个月1天", DateUtils.countdownValue(event, CountdownUnit.MONTHS, now))
    }

    @Test fun anniversaryKeepsElapsedAndNextOccurrenceSeparate() {
        val event = event(LocalDate.of(2020, 12, 21)).copy(
            category = CategoryStore.ID_ANNIVERSARY,
            repeatType = 4,
        )
        assertEquals(2177L, DateUtils.anniversaryElapsedDays(event, now))
        assertEquals(LocalDate.of(2026, 12, 21), DateUtils.effectiveDate(event, now))
        assertEquals("14", DateUtils.countdownValue(event, CountdownUnit.DAYS, now))
    }

    @Test fun futureAnniversaryHasNotAccumulatedElapsedDays() {
        assertNull(DateUtils.anniversaryElapsedDays(
            event(now.plusDays(1)).copy(category = CategoryStore.ID_ANNIVERSARY), now,
        ))
        assertNull(DateUtils.anniversaryElapsedDays(event(now.minusDays(1)), now))
    }

    @Test fun anniversaryDefaultUsesAnchorWithoutChangingRecurrence() {
        val start = LocalDate.of(2020, 12, 21)
        val anniversary = event(start).copy(category = CategoryStore.ID_ANNIVERSARY)
        assertEquals(true, DateUtils.usesElapsedAnniversary(anniversary, now))
        assertEquals(false, DateUtils.usesElapsedAnniversary(anniversary, start.minusDays(1)))
        assertEquals(false, DateUtils.usesElapsedAnniversary(event(start), now))
        assertEquals("2177", DateUtils.formatCountSpan(start, CountdownUnit.DAYS, now))
        assertEquals("311周0天", DateUtils.formatCountSpan(start, CountdownUnit.WEEKS, now))
        assertEquals("71个月16天", DateUtils.formatCountSpan(start, CountdownUnit.MONTHS, now))
        assertEquals("14", DateUtils.countdownValue(anniversary, CountdownUnit.DAYS, now))
        val future = anniversary.copy(epochDay = now.plusYears(2).toEpochDay())
        assertEquals(future.epochDay, DateUtils.presentationEpochDay(future, false, now))
    }

    @Test fun anniversaryAppliesUnitAvailabilityToEachBasis() {
        val anniversary = event(LocalDate.of(2020, 12, 21)).copy(
            category = CategoryStore.ID_ANNIVERSARY,
        )
        val elapsedDay = DateUtils.presentationEpochDay(anniversary, true, now)
        val nextDay = DateUtils.presentationEpochDay(anniversary, false, now)
        assertEquals(anniversary.epochDay, elapsedDay)
        assertEquals(LocalDate.of(2026, 12, 21).toEpochDay(), nextDay)
        val elapsed = CountdownSpan(LocalDate.ofEpochDay(elapsedDay), now)
        val next = CountdownSpan(LocalDate.ofEpochDay(nextDay), now)
        assertEquals(CountdownUnit.MONTHS, elapsed.resolve(CountdownUnit.MONTHS))
        assertEquals("71个月16天", elapsed.format(CountdownUnit.MONTHS))
        assertEquals(CountdownUnit.DAYS, next.resolve(CountdownUnit.MONTHS))
        assertEquals("14", next.format(CountdownUnit.MONTHS))
        assertEquals(CountdownUnit.WEEKS, next.nextUnit(CountdownUnit.MONTHS))
        assertEquals(elapsedDay, DateUtils.presentationEpochDay(anniversary, true, now))
    }

    @Test fun birthdayShowsZodiacBeforeAge() {
        val birth = LocalDate.of(2004, 11, 4)
        val event = event(birth).copy(
            category = CategoryStore.ID_BIRTHDAY,
            birthEpochDay = birth.toEpochDay(),
            repeatType = 4,
        )
        assertEquals("属猴 · 距离 23 岁", DateUtils.birthdayLine(event, now))
        assertEquals("属猴 · 22 岁", DateUtils.birthdayLine(event, LocalDate.of(2026, 11, 4)))
    }
}
