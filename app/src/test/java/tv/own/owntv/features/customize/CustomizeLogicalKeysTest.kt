package tv.own.owntv.features.customize

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource

class CustomizeLogicalKeysTest {

    private fun row() = LiveChannelRow(
        channel = LiveChannelRef(channelId = 88, identityKey = "n:news", name = "News"),
        sources = listOf(
            LiveSource(
                sourceRowId = 601, channelId = 88, sourceId = 5, name = "News HD",
                remoteId = "r601", streamUrl = "http://x/601.ts",
            ),
        ),
    )

    @Test
    fun `logical customization key wins and legacy source keys remain fallbacks`() {
        val r = row()
        val logicalKey = CustomizeKeys.logicalChannelKey("n:news")
        val legacyKey = "5:r601"
        assertEquals(logicalKey, logicalCustomizeKey(r))
        assertEquals("ch:n:news", logicalKey)

        val both = SectionCustomizations(
            itemNames = mapOf(legacyKey to "Old name", logicalKey to "New name"),
            hiddenItems = mapOf(legacyKey to "Old name"),
        )
        assertEquals("New name", both.logicalDisplayName(r))
        assertTrue(both.logicalHidden(r))

        val legacyOnly = SectionCustomizations(itemNames = mapOf(legacyKey to "Legacy name"))
        assertEquals("Legacy name", legacyOnly.logicalDisplayName(r))
        assertFalse(legacyOnly.logicalHidden(r))
        assertEquals("News", SectionCustomizations().logicalDisplayName(r))
    }
}
