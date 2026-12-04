package com.dojo.aisomedo.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class HourMinuteTest {
    @Test fun dropsSecondsAndKeepsOtherValues() {
        assertEquals("18:30", hourMinute("18:30:00"))
        assertEquals("09:05", hourMinute("09:05"))
        assertEquals("", hourMinute(""))
        assertEquals("Seçin", hourMinute("Seçin"))
    }
}
