package com.smashsus.playpulse.ui

import androidx.compose.ui.text.font.FontWeight
import com.smashsus.playpulse.ui.cine.HeaderFace
import com.smashsus.playpulse.ui.cine.PlayPulseFonts
import com.smashsus.playpulse.ui.m3e.PlayPulseHeaders
import com.smashsus.playpulse.ui.m3e.PlayPulseTypography
import com.smashsus.playpulse.ui.m3e.pageTitle
import com.smashsus.playpulse.ui.m3e.rowHeader
import com.smashsus.playpulse.ui.m3e.wordmark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The header face contract (docs/M3E_MIGRATION.md "Type"): [PlayPulseHeaders.FACE] drives display*,
 * headline* and the rowHeader / pageTitle / wordmark styles; body, label and title* stay on Roboto Flex.
 */
class PlayPulseHeadersTest {

    @Test fun faceDrivesTheAppsTypography() {
        val head = PlayPulseFonts.headerFamily(PlayPulseHeaders.FACE)
        val t = PlayPulseTypography
        for (s in listOf(t.displayLarge, t.displayMedium, t.displaySmall, t.headlineLarge, t.headlineMedium, t.headlineSmall)) {
            assertSame(head, s.fontFamily)
        }
        assertSame(head, t.rowHeader.fontFamily)
        assertSame(head, t.pageTitle.fontFamily)
        assertSame(head, t.wordmark.fontFamily)
    }

    @Test fun everyFaceDrivesHeadersOnly() {
        for (face in HeaderFace.entries) {
            val t = PlayPulseTypography(face)
            val head = PlayPulseFonts.headerFamily(face)
            for (s in listOf(
                t.displayLarge, t.displayMedium, t.displaySmall, t.headlineLarge, t.headlineMedium, t.headlineSmall,
                t.displaySmallEmphasized, t.headlineSmallEmphasized,
            )) assertSame("$face header", head, s.fontFamily)
            assertSame("$face rowHeader", head, t.rowHeader.fontFamily)
            assertSame("$face pageTitle", head, t.pageTitle.fontFamily)
            assertSame("$face wordmark", head, t.wordmark.fontFamily)
            assertEquals(FontWeight.SemiBold, t.rowHeader.fontWeight)
            assertEquals(FontWeight.SemiBold, t.pageTitle.fontWeight)
            assertEquals(FontWeight.SemiBold, t.wordmark.fontWeight)
            assertEquals(18f, t.wordmark.fontSize.value, 0.01f)
            assertTrue("$face wordmark is tracked", t.wordmark.letterSpacing.value >= 0.15f)
            // The row header is titleLarge's size (a wide face's tuning may set it smaller, never larger).
            assertTrue("$face rowHeader size", t.rowHeader.fontSize.value in 16f..t.titleLarge.fontSize.value)
            for (s in listOf(
                t.titleLarge, t.titleMedium, t.titleSmall, t.bodyLarge, t.bodyMedium, t.bodySmall,
                t.labelLarge, t.labelMedium, t.labelSmall, t.titleLargeEmphasized, t.bodyMediumEmphasized,
            )) assertSame("$face body stays Roboto Flex", PlayPulseFonts.family, s.fontFamily)
        }
    }

    @Test fun facesAreDistinct() {
        val families = HeaderFace.entries.map { PlayPulseFonts.headerFamily(it) }
        assertEquals(families.size, families.toSet().size)
        assertSame(PlayPulseFonts.family, PlayPulseFonts.headerFamily(HeaderFace.ROBOTO_FLEX))
        for (face in HeaderFace.entries) assertEquals(face, PlayPulseFonts.headerFaceOf(PlayPulseFonts.headerFamily(face)))
    }
}
