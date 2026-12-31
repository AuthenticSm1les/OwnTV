package tv.own.owntv.features.customize

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.live.LogicalCustomizeRow
import tv.own.owntv.core.live.LogicalCustomizeSnapshot
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource

class CustomizeLogicalKeysTest {

    private fun liveRow(
        channelId: Long = 88L,
        identityKey: String = "n:news",
        name: String = "News",
        originalName: String? = "Provider News",
    ) = LiveChannelRow(
        channel = LiveChannelRef(
            channelId = channelId,
            identityKey = identityKey,
            name = name,
            originalName = originalName,
        ),
        sources = listOf(
            LiveSource(
                sourceRowId = 601, channelId = channelId, sourceId = 5, name = "News HD",
                remoteId = "r601", streamUrl = "http://x/601.ts",
            ),
        ),
    )

    private fun entry(
        row: LiveChannelRow = liveRow(),
        hidden: Boolean = false,
        hiddenKeys: List<String> = emptyList(),
        linkedFolderIds: Set<Long> = emptySet(),
    ) = LogicalCustomizeRow(
        row = row,
        hidden = hidden,
        hiddenKeys = hiddenKeys,
        linkedFolderIds = linkedFolderIds,
    )

    @Test
    fun `logical customize row maps key id display original name and legacy rename`() {
        val cust = SectionCustomizations(itemNames = mapOf("5:r601" to "Renamed"))
        val mapped = logicalCustomizeItemRow(
            entry(row = liveRow(name = "Renamed")),
            contextKey = "custom:mine",
            isCustomContext = true,
            cust = cust,
        )
        assertEquals(CustomizeKeys.logicalChannelKey("n:news"), mapped.key)
        assertEquals("ch:n:news", mapped.key)
        assertEquals(88L, mapped.itemId)
        assertEquals("Provider News", mapped.originalName)
        assertEquals("Renamed", mapped.displayName)
        assertTrue(mapped.renamed)
        assertFalse(mapped.hidden)
        assertFalse(mapped.fromLinkedFolder)
    }

    @Test
    fun `item hidden state uses hidden keys only and not category-hidden flag`() {
        val cust = SectionCustomizations(hiddenItems = mapOf("ch:n:news" to "News"))
        val categoryHidden = logicalCustomizeItemRow(entry(hidden = true), "custom:mine", true, cust)
        assertFalse(categoryHidden.hidden)
        assertFalse(categoryHidden.renamed)

        val itemHidden = logicalCustomizeItemRow(
            entry(hidden = true, hiddenKeys = listOf("ch:n:news")),
            "custom:mine",
            true,
            SectionCustomizations(),
        )
        assertTrue(itemHidden.hidden)
    }

    @Test
    fun `original name falls back to row name when Core has no base name`() {
        val mapped = logicalCustomizeItemRow(
            entry(row = liveRow(name = "Customized", originalName = null)),
            "5:cat",
            false,
            SectionCustomizations(),
        )
        assertEquals("Customized", mapped.originalName)
        assertEquals("Customized", mapped.displayName)
        assertEquals("ch:n:news", mapped.key)
    }

    @Test
    fun `fromLinkedFolder is scoped to the current custom category folders`() {
        val cust = SectionCustomizations(
            linkedFolderIds = mapOf(
                "custom:mine" to listOf(10L),
                "custom:other" to listOf(20L),
            ),
        )
        val shared = entry(linkedFolderIds = setOf(10L))
        assertTrue(logicalCustomizeItemRow(shared, "custom:mine", isCustomContext = true, cust = cust).fromLinkedFolder)
        assertFalse(logicalCustomizeItemRow(shared, "custom:other", isCustomContext = true, cust = cust).fromLinkedFolder)
        assertFalse(logicalCustomizeItemRow(shared, "5:cat", isCustomContext = false, cust = cust).fromLinkedFolder)
        assertFalse(
            logicalCustomizeItemRow(entry(linkedFolderIds = setOf(99L)), "custom:mine", isCustomContext = true, cust = cust)
                .fromLinkedFolder,
        )
    }

    @Test
    fun `snapshot rows map in snapshot order`() {
        val snapshot = LogicalCustomizeSnapshot(
            rows = listOf(
                entry(row = liveRow(channelId = 3, identityKey = "n:three", name = "Three")),
                entry(row = liveRow(channelId = 1, identityKey = "n:one", name = "One")),
                entry(row = liveRow(channelId = 2, identityKey = "n:two", name = "Two")),
            ),
        )
        val mapped = snapshot.rows.map { logicalCustomizeItemRow(it, "5:cat", false, SectionCustomizations()) }
        assertEquals(listOf(3L, 1L, 2L), mapped.map { it.itemId })
        assertEquals(listOf("ch:n:three", "ch:n:one", "ch:n:two"), mapped.map { it.key })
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
}
