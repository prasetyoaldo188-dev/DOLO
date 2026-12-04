package id.prasetyoaldo.dolo.data.download.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContentRangeTest {
    @Test
    fun parsesCompleteRange() {
        assertEquals(
            ContentRange(start = 0L, end = 99L, total = 100L),
            ContentRangeParser.parse("bytes 0-99/100"),
        )
    }

    @Test
    fun parsesRangeWithUnknownTotal() {
        assertEquals(
            ContentRange(start = 50L, end = 99L, total = null),
            ContentRangeParser.parse("bytes 50-99/*"),
        )
    }

    @Test
    fun parsesUnsatisfiedRange() {
        assertEquals(
            ContentRange(start = null, end = null, total = 100L),
            ContentRangeParser.parse("bytes */100"),
        )
    }

    @Test
    fun rejectsMalformedRanges() {
        assertNull(ContentRangeParser.parse(null))
        assertNull(ContentRangeParser.parse(""))
        assertNull(ContentRangeParser.parse("bytes 100-50/200"))
        assertNull(ContentRangeParser.parse("bytes 0-100/100"))
        assertNull(ContentRangeParser.parse("items 0-1/2"))
    }
}
