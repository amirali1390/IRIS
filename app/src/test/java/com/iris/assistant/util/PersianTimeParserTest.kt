package com.iris.assistant.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PersianTimeParserTest {
    @Test fun parsesPersianDigits() {
        assertEquals("07:30", PersianTimeParser.extractFromUtterance("آلارم ساعت ۷:۳۰"))
    }

    @Test fun parsesArabicIndicDigits() {
        assertEquals(7 to 5, PersianTimeParser.parseClockTime("٠٧:٠٥"))
    }

    @Test fun acceptsHourOnlyWhenClockWordIsPresent() {
        assertEquals("07:00", PersianTimeParser.extractFromUtterance("ساعت ۷"))
        assertNull(PersianTimeParser.extractFromUtterance("ساعت چنده؟"))
    }

    @Test fun rejectsOutOfRangeTimes() {
        assertNull(PersianTimeParser.parseClockTime("24:00"))
        assertNull(PersianTimeParser.parseClockTime("07:60"))
        assertNull(PersianTimeParser.extractFromUtterance("آلارم ۲۵:۷۰"))
    }

    @Test fun preservesMinutesAndDoesNotInventDefaultTime() {
        assertEquals("07:35", PersianTimeParser.extractFromUtterance("آلارم ۷:۳۵"))
        assertNull(PersianTimeParser.extractFromUtterance("آلارم تنظیم کن"))
    }
}
