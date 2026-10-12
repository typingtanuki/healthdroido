package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class TabSwipeTest {
    @Test
    fun horizontalSwipesChangeOneTabAndStayWithinBounds() {
        assertEquals(2, tabIndexAfterSwipe(1, -81f, 3))
        assertEquals(0, tabIndexAfterSwipe(1, 81f, 3))
        assertEquals(0, tabIndexAfterSwipe(0, 100f, 3))
        assertEquals(3, tabIndexAfterSwipe(3, -100f, 3))
        assertEquals(1, tabIndexAfterSwipe(1, 80f, 3))
    }
}
