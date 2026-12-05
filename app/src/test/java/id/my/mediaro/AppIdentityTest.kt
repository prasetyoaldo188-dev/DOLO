package id.my.mediaro

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIdentityTest {

    @Test
    fun applicationIdMatchesReleaseIdentity() {
        assertEquals("id.my.mediaro", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun initialVersionIsSet() {
        assertEquals("0.2.0", BuildConfig.VERSION_NAME)
        assertEquals(2L, BuildConfig.VERSION_CODE.toLong())
    }
}
