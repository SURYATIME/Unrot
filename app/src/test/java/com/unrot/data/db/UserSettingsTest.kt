package com.unrot.data.db

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSettingsTest {

    @Test
    fun userSettings_defaultNoScrollValuesAreFalse() {
        val settings = UserSettingsEntity()
        assertFalse(settings.noScrollInstagram)
        assertFalse(settings.noScrollYoutube)
    }

    @Test
    fun userSettings_canToggleNoScrollValues() {
        val settings = UserSettingsEntity()
        val updated = settings.copy(noScrollInstagram = true, noScrollYoutube = true)
        assertTrue(updated.noScrollInstagram)
        assertTrue(updated.noScrollYoutube)
    }
}
