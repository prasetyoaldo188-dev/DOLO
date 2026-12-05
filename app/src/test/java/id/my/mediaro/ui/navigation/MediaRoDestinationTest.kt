package id.my.mediaro.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class MediaRoDestinationTest {

    @Test
    fun exposesFourPrimaryDestinations() {
        assertEquals(4, MediaRoDestination.entries.size)
    }

    @Test
    fun homeIsTheFirstDestination() {
        assertEquals(MediaRoDestination.HOME, MediaRoDestination.entries.first())
    }
}
