package tv.own.owntv.features.customize

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.customize.CustomizeKeys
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
        linkedFoldersByCustom: Map<String, Set<Long>> = emptyMap(),
        baseName: String = row.channel.originalName ?: row.channel.name,
        displayName: String = row.channel.name,
        renamed: Boolean = displayName != baseName,
        categoryHidden: Boolean = false,
        sealed: Boolean = false,
    ) = LogicalCustomizeRow(
        row = row,
        hidden = hidden,
        hiddenKeys = hiddenKeys,
        linkedFolderIds = linkedFolderIds,
        linkedFoldersByCustom = linkedFoldersByCustom,
        baseName = baseName,
        displayName = displayName,
        renamed = renamed,
        categoryHidden = categoryHidden,
        sealed = sealed,
    )

    @Test
    fun `logical customize row maps key id and Core display fields`() {
        val mapped = logicalCustomizeItemRow(
            entry(
                row = liveRow(name = "Renamed"),
                baseName = "Provider News",
                displayName = "Renamed",
                renamed = true,
            ),
            contextKey = "custom:mine",
            isCustomContext = true,
        )
        assertEquals(CustomizeKeys.logicalChannelKey("n:news"), mapped.key)
        assertEquals("ch:n:news", mapped.key)
        assertEquals(88L, mapped.itemId)
        assertEquals("Provider News", mapped.originalName)
        assertEquals("Renamed", mapped.displayName)
        assertTrue(mapped.renamed)
        assertFalse(mapped.hidden)
        assertFalse(mapped.categoryHidden)
        assertFalse(mapped.sealed)
        assertFalse(mapped.fromLinkedFolder)
    }

    @Test
    fun `item hidden comes from Core item hidden flag only`() {
        val hidden = logicalCustomizeItemRow(
            entry(hidden = true, hiddenKeys = listOf("ch:n:news"), categoryHidden = true, sealed = true),
            "custom:mine",
            true,
        )
        assertTrue(hidden.hidden)
        assertTrue(hidden.categoryHidden)
        assertTrue(hidden.sealed)

        val notItemHidden = logicalCustomizeItemRow(
            entry(hidden = false, categoryHidden = true, sealed = true),
            "custom:mine",
            true,
        )
        assertFalse(notItemHidden.hidden)
        assertTrue(notItemHidden.categoryHidden)
        assertTrue(notItemHidden.sealed)
    }

    @Test
    fun `Core base name defaults to original name or row name`() {
        val withOriginal = logicalCustomizeItemRow(
            entry(row = liveRow(name = "Customized", originalName = "Provider News")),
            "5:cat",
            false,
        )
        assertEquals("Provider News", withOriginal.originalName)
        assertEquals("Customized", withOriginal.displayName)
        assertTrue(withOriginal.renamed)

        val withoutOriginal = logicalCustomizeItemRow(
            entry(row = liveRow(name = "Customized", originalName = null)),
            "5:cat",
            false,
        )
        assertEquals("Customized", withoutOriginal.originalName)
        assertEquals("Customized", withoutOriginal.displayName)
        assertFalse(withoutOriginal.renamed)
    }

    @Test
    fun `fromLinkedFolder uses Core per-custom membership and ignores legacy union`() {
        val entry = entry(
            linkedFolderIds = setOf(10L),
            linkedFoldersByCustom = mapOf("custom:mine" to setOf(10L)),
        )
        assertTrue(logicalCustomizeItemRow(entry, "custom:mine", isCustomContext = true).fromLinkedFolder)
        assertFalse(logicalCustomizeItemRow(entry, "custom:other", isCustomContext = true).fromLinkedFolder)
        // Outside a custom category the linked folders don't apply, even if the row follows one.
        assertFalse(logicalCustomizeItemRow(entry, "custom:mine", isCustomContext = false).fromLinkedFolder)

        val legacyUnionOnly = entry(linkedFolderIds = setOf(10L))
        assertFalse(logicalCustomizeItemRow(legacyUnionOnly, "custom:mine", isCustomContext = true).fromLinkedFolder)
    }

    @Test
    fun `category hidden and sealed stay distinct from item hidden in visibility filter`() {
        val categoryHidden = logicalCustomizeItemRow(
            entry(hidden = false, categoryHidden = true),
            "5:cat",
            false,
        )
        assertFalse(categoryHidden.hidden)
        assertTrue(categoryHidden.categoryHidden)
        assertTrue(CustomizeVisibilityFilter.ALL.accepts(categoryHidden.hidden))
        assertTrue(CustomizeVisibilityFilter.VISIBLE.accepts(categoryHidden.hidden))
        assertFalse(CustomizeVisibilityFilter.HIDDEN.accepts(categoryHidden.hidden))

        val sealed = logicalCustomizeItemRow(
            entry(hidden = false, sealed = true),
            "5:cat",
            false,
        )
        assertFalse(sealed.hidden)
        assertTrue(sealed.sealed)
        assertTrue(CustomizeVisibilityFilter.VISIBLE.accepts(sealed.hidden))
        assertFalse(CustomizeVisibilityFilter.HIDDEN.accepts(sealed.hidden))

        // The hide action toggles only item hidden; category states stay untouched.
        val toggled = sealed.copy(hidden = !sealed.hidden)
        assertTrue(toggled.hidden)
        assertTrue(toggled.sealed)
        assertFalse(toggled.categoryHidden)
    }

    @Test
    fun `VOD item rows default category states off`() {
        val row = CustomizeItemRow(
            key = "m:1",
            itemId = 1L,
            originalName = "Movie",
            displayName = "Movie",
            hidden = false,
            renamed = false,
        )
        assertFalse(row.categoryHidden)
        assertFalse(row.sealed)
        assertFalse(row.fromLinkedFolder)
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
        val mapped = snapshot.rows.map { logicalCustomizeItemRow(it, "5:cat", false) }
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
