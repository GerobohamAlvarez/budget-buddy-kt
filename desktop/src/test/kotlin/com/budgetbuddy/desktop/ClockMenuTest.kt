package com.budgetbuddy.desktop

import java.awt.Point
import java.awt.Rectangle
import kotlin.test.Test
import kotlin.test.assertEquals

/** The menu is 288 by 230, and leaves 8 around it. */
class ClockMenuTest {
    @Test
    fun `goes over the clock with the taskbar below`() {
        val free = Rectangle(0, 0, 1280, 672)
        assertEquals(Point(812, 434), menuPlace(Point(1100, 700), free))
        // In the corner it does not leave the screen.
        assertEquals(Point(984, 434), menuPlace(Point(1279, 719), free))
    }

    @Test
    fun `stays inside with the taskbar on another side or another screen`() {
        assertEquals(Point(812, 56), menuPlace(Point(1100, 20), Rectangle(0, 48, 1280, 672)))
        assertEquals(Point(70, 434), menuPlace(Point(30, 700), Rectangle(62, 0, 1218, 672)))
        assertEquals(Point(-1908, 802), menuPlace(Point(-1900, 1060), Rectangle(-1916, 0, 1916, 1040)))
    }
}
