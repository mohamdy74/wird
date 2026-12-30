package com.wird.quran

import com.wird.quran.data.remote.AppUpdater
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class AppUpdaterVersionTest {

    @Test
    fun detectsNewerPatchAndMinorVersions() {
        assertTrue(AppUpdater.compareVersions("2.3.0", "2.2.0") > 0)
        assertTrue(AppUpdater.compareVersions("v2.3.1", "2.3.0") > 0)
        assertTrue(AppUpdater.compareVersions("3.0.0", "2.9.9") > 0)
    }

    @Test
    fun treatsEqualOrOlderVersionsAsNotNewer() {
        assertEquals(0, AppUpdater.compareVersions("v2.3.0", "2.3.0"))
        assertTrue(AppUpdater.compareVersions("2.1.0", "2.3.0") < 0)
    }
}
