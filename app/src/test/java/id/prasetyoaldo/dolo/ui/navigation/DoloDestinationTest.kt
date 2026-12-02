package id.prasetyoaldo.dolo.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class DoloDestinationTest {

    @Test
    fun exposesFourPrimaryDestinations() {
        assertEquals(4, DoloDestination.entries.size)
    }

    @Test
    fun homeIsTheFirstDestination() {
        assertEquals(DoloDestination.HOME, DoloDestination.entries.first())
    }
}
