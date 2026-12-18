package com.example.vayu.ui.onboarding

import com.example.vayu.core.backup.EXCLUDED_BACKUP_PREFERENCE_KEYS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntroLogicTest {

    @Test
    fun shouldShowIntro_returnsTrueOnlyWhenFalse() {
        assertTrue(shouldShowIntro(false))
        assertFalse(shouldShowIntro(true))
        assertFalse(shouldShowIntro(null))
    }

    @Test
    fun resolveIntroBackAction_goesToPreviousPageOrSkipsOnFirst() {
        assertEquals(IntroBackAction.Skip, resolveIntroBackAction(0))
        assertEquals(IntroBackAction.GoToPage(0), resolveIntroBackAction(1))
        assertEquals(IntroBackAction.GoToPage(1), resolveIntroBackAction(2))
        assertEquals(IntroBackAction.GoToPage(2), resolveIntroBackAction(3))
    }

    @Test
    fun introSeenKey_isExcludedFromBackup() {
        assertTrue("intro_seen" in EXCLUDED_BACKUP_PREFERENCE_KEYS)
    }
}
