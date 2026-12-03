package id.prasetyoaldo.dolo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaTypeTest {

    @Test
    fun storageValuesAreStable() {
        assertEquals("video", MediaType.VIDEO.storageValue)
        assertEquals("audio", MediaType.AUDIO.storageValue)
        assertEquals("image", MediaType.IMAGE.storageValue)
        assertEquals("unknown", MediaType.UNKNOWN.storageValue)
        assertEquals("other", MediaType.OTHER.storageValue)
    }

    @Test
    fun unknownStorageValueFallsBackToOther() {
        assertEquals(MediaType.OTHER, MediaType.fromStorageValue("document"))
        assertEquals(MediaType.OTHER, MediaType.fromStorageValue(null))
    }
}
