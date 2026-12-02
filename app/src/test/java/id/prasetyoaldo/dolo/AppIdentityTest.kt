package id.prasetyoaldo.dolo

import org.junit.Assert.assertEquals
import org.junit.Test

class AppIdentityTest {

    @Test
    fun applicationIdMatchesReleaseIdentity() {
        assertEquals("id.prasetyoaldo.dolo", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun initialVersionIsSet() {
        assertEquals("0.1.0", BuildConfig.VERSION_NAME)
        assertEquals(1L, BuildConfig.VERSION_CODE.toLong())
    }
}
