package com.chayewuu.hypermatter.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CountdownEventStyleTest {
    private val event = CountdownEvent(
        id = "test-event",
        title = "Birthday",
        epochDay = 20_000,
        category = CategoryStore.ID_BIRTHDAY,
        repeatType = 5,
        lunarMonth = -2,
        lunarDay = 15,
    )

    @Test fun visualEditsDoNotChangeTheExternalEventData() {
        val styled = event.copy(
            wallpaperUri = "content://wallpaper",
            wallpaperBlur = 48,
            fontScale = 1.4f,
            textColorCustom = 0xFFE0E0E0,
            shadowBlur = 8f,
        )
        assertEquals(event, styled.withoutDetailStyle())
    }

    @Test fun changingTitleOrLunarRuleChangesTheExternalEventData() {
        val styled = event.copy(fontScale = 1.4f)
        assertNotEquals(event, styled.copy(title = "New title").withoutDetailStyle())
        assertNotEquals(event, styled.copy(lunarDay = 16).withoutDetailStyle())
    }
}
