package tv.own.owntv.features.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.launcher.LauncherDeepLink
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.settings.StartupChannelRef

class StartupChannelSupportTest {

    private fun row(
        channelId: Long = 88L,
        sourceId: Long = 7L,
        remoteId: String = "stream-42",
        sources: List<LiveSource>? = null,
    ) = LiveChannelRow(
        channel = LiveChannelRef(
            channelId = channelId,
            identityKey = "n:news",
            name = "News HD",
            number = 4,
            primarySourceId = sourceId.takeIf { it > 0L },
        ),
        sources = sources ?: listOf(
            LiveSource(
                sourceRowId = 501,
                channelId = channelId,
                sourceId = sourceId,
                name = "News HD",
                remoteId = remoteId,
                streamUrl = "http://x/501.ts",
            ),
        ),
        selectedPreviewSource = sources?.firstOrNull() ?: LiveSource(
            sourceRowId = 501,
            channelId = channelId,
            sourceId = sourceId,
            name = "News HD",
            remoteId = remoteId,
            streamUrl = "http://x/501.ts",
        ),
    )

    @Test
    fun `logical startup reference keeps legacy fields and stores logical identity outside itemId`() {
        val ref = row().toStartupChannelRef()!!
        assertEquals(7L, ref.sourceId)
        assertEquals("stream-42", ref.remoteId)
        assertEquals("News HD", ref.name)
        assertEquals(-1L, ref.itemId)
        assertEquals(88L, ref.channelId)
        assertEquals("n:news", ref.identityKey)
    }

    @Test
    fun `source-less logical startup reference is valid with sourceId zero`() {
        val ref = row(sourceId = 0L, sources = emptyList()).toStartupChannelRef()!!
        assertEquals(0L, ref.sourceId)
        assertEquals(-1L, ref.itemId)
        assertEquals(88L, ref.channelId)
        assertEquals("n:news", ref.identityKey)
        assertEquals(ref, StartupChannelRef.fromJson(ref.toJson().toString()))
    }

    @Test
    fun `startup reference matches logical row by logical id then identity key then legacy fields`() {
        val row = row()
        val logical = row.toStartupChannelRef()!!
        assertTrue(logical.matchesStartupRow(row))
        // A mismatching logical id wins over otherwise matching legacy fields.
        assertFalse(logical.copy(channelId = 99L).matchesStartupRow(row))
        // Identity key is tried when no logical id is stored.
        assertTrue(logical.copy(channelId = null).matchesStartupRow(row))
        assertFalse(logical.copy(channelId = null, identityKey = "n:other").matchesStartupRow(row))
        // Old references use the legacy source fields; sourceId 0 is not a source mismatch.
        val legacyRef = StartupChannelRef(sourceId = 7L, remoteId = "stream-42", name = "Old news", itemId = 999L)
        assertTrue(legacyRef.matchesStartupRow(row))
        val otherRef = StartupChannelRef(sourceId = 8L, remoteId = "stream-43", name = "Other", itemId = 99L)
        assertFalse(otherRef.matchesStartupRow(row))
        val sourceLessLegacy = StartupChannelRef(sourceId = 0L, remoteId = null, name = "News HD", itemId = 999L)
        assertTrue(sourceLessLegacy.matchesStartupRow(row))
    }

    @Test
    fun `startup reference serialization keeps logical identity and legacy fields`() {
        val ref = row().toStartupChannelRef()!!
        val restored = StartupChannelRef.fromJson(ref.toJson().toString())
        assertEquals(ref, restored)
    }

    @Test
    fun `logical startup deep link emits identity key first and logical id fallback`() {
        val ref = row().toStartupChannelRef()!!
        assertEquals(
            LauncherDeepLink.Live(identityKey = "n:news", itemId = 88L),
            ref.toLogicalDeepLink(),
        )
        assertEquals(
            LauncherDeepLink.Live(itemId = 88L),
            ref.copy(identityKey = null).toLogicalDeepLink(),
        )
        assertEquals(
            LauncherDeepLink.Live(identityKey = "n:news"),
            ref.copy(channelId = null).toLogicalDeepLink(),
        )
        assertNull(ref.copy(channelId = null, identityKey = null, sourceId = 0L, itemId = -1L).toLogicalDeepLink())
    }

    @Test
    fun `restored startup reference with removed source resolves by identity key`() {
        // Core backup restore clears a sourceId whose playlist was removed but keeps the portable
        // logical identity; the startup deep link must still resolve by identityKey, not the source.
        val restored = StartupChannelRef(
            sourceId = 0L, remoteId = "stream-42", name = "News HD", itemId = -1L,
            channelId = null, identityKey = "n:news",
        )
        assertTrue(restored.matchesStartupRow(row()))
        assertEquals(
            LauncherDeepLink.Live(identityKey = "n:news"),
            restored.toLogicalDeepLink(),
        )
    }

    @Test
    fun `legacy startup reference maps to source based logical link and item fallback`() {
        val legacy = StartupChannelRef(sourceId = 7L, remoteId = "stream-42", name = "News HD", itemId = 501L)
        assertEquals(
            LauncherDeepLink.Live(sourceId = 7L, remoteId = "stream-42", name = "News HD"),
            legacy.toLogicalDeepLink(),
        )
        val nameOnly = StartupChannelRef(sourceId = 7L, remoteId = null, name = "News HD", itemId = 501L)
        assertEquals(
            LauncherDeepLink.Live(sourceId = 7L, name = "News HD"),
            nameOnly.toLogicalDeepLink(),
        )
        val itemOnly = StartupChannelRef(sourceId = 0L, remoteId = null, name = "News HD", itemId = 501L)
        assertEquals(LauncherDeepLink.Live(itemId = 501L), itemOnly.toLogicalDeepLink())
    }
}
