package tv.own.owntv.features.customize

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun `customize items display name uses provider original name as fallback and detects renames`() {
        val r = row()
        val renamed = SectionCustomizations(
            itemNames = mapOf("5:r601" to "Legacy rename"),
            hiddenItems = mapOf("v:5:r601" to "News HD"),
        )
        assertEquals("Legacy rename", renamed.logicalDisplayName(r, "News HD"))
        assertTrue(renamed.logicalRenamed(r))
        assertTrue(renamed.logicalHidden(r))
        assertFalse(SectionCustomizations().logicalRenamed(r))
        assertEquals("News HD", SectionCustomizations().logicalDisplayName(r, "News HD"))
    }

    @Test
    fun `legacy and variant keys report their playlist and logical keys do not`() {
        assertEquals(5L, customizationKeySourceId("5:r601"))
        assertEquals(7L, customizationKeySourceId("v:7:remote:with:colons"))
        assertNull(customizationKeySourceId("ch:n:news"))
        assertNull(customizationKeySourceId("custom:uuid"))
        assertTrue(isCustomizationKeyOwnedBy("5:r601", setOf(5L)))
        assertTrue(isCustomizationKeyOwnedBy("v:5:r601", setOf(5L)))
        assertFalse(isCustomizationKeyOwnedBy("v:5:r601", setOf(6L)))
        assertFalse(isCustomizationKeyOwnedBy("ch:n:news", setOf(5L)))
    }

    @Test
    fun `manual positions keep moved rows at their slot and leave other rows in order`() {
        val rows = listOf(1L, 2L, 3L, 4L)
        val ordered = orderLogicalByManualPositions(rows, mapOf(3L to 0, 1L to 2)) { it }
        assertEquals(listOf(3L, 2L, 1L, 4L), ordered)
        assertEquals(rows, orderLogicalByManualPositions(rows, emptyMap()) { it })
    }
}
