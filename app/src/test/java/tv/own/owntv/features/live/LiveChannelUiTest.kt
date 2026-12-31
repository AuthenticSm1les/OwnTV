package tv.own.owntv.features.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.model.ResolvedLiveSource

/** Pure logical-channel UI helpers: identity, customization keys and the legacy source adapter seam. */
class LiveChannelUiTest {

    private fun source(
        rowId: Long,
        channelId: Long = 11L,
        playlist: Long = 3L,
        name: String = "Sky Cinema ᴴᴰ",
        provider: String? = null,
        catchup: Boolean = false,
        catchupDays: Int = 0,
        pinned: Boolean = false,
    ) = LiveSource(
        sourceRowId = rowId,
        channelId = channelId,
        sourceId = playlist,
        playlistName = "Playlist $playlist",
        name = name,
        providerName = provider,
        streamUrl = "http://example.test/$rowId.ts",
        remoteId = "remote-$rowId",
        catchup = catchup,
        catchupDays = catchupDays,
        isPinned = pinned,
    )

    private fun row(vararg sources: LiveSource, categories: Set<Long> = setOf(7L)): LiveChannelRow {
        val primary = sources.first()
        return LiveChannelRow(
            channel = LiveChannelRef(
                channelId = primary.channelId,
                identityKey = "n:sky cinema",
                name = "Sky Cinema",
                originalName = "DE| Sky Cinema",
                number = 42,
                sourceCount = sources.size,
            ),
            sources = sources.toList(),
            selectedPreviewSource = primary,
            categories = categories,
            catchUpAvailable = sources.any { it.catchup },
            catchUpDays = sources.maxOfOrNull { it.catchupDays } ?: 0,
        )
    }

    @Test
    fun `logical identity and customization keys use the logical channel key`() {
        val r = row(source(101), source(102, playlist = 4))
        assertEquals(11L, r.id)
        assertEquals(42, r.number)
        assertEquals("ch:n:sky cinema", r.logicalKey)
        val keys = r.customizationKeys()
        assertEquals("ch:n:sky cinema", keys.first())
        assertTrue("v:3:remote-101" in keys)
        assertTrue("3:remote-101" in keys)
        assertTrue("v:4:remote-102" in keys)
    }

    @Test
    fun `source adapter keeps the logical identity and display metadata`() {
        val r = row(source(101, playlist = 3), source(102, playlist = 4))
        val adapter = r.toSourceAdapter(r.sources[1])
        assertEquals(102L, adapter.id)
        assertEquals(11L, adapter.channelId)
        assertEquals(4L, adapter.sourceId)
        assertEquals("Sky Cinema", adapter.name)
        assertEquals(42, adapter.number)
        assertEquals("http://example.test/102.ts", adapter.streamUrl)
    }

    @Test
    fun `legacy adapter carries the widest archive across active sources`() {
        val r = row(source(101, catchup = false), source(102, catchup = true, catchupDays = 7))
        assertTrue(r.catchup)
        assertEquals(7, r.catchupDays)
        val legacy = r.toLegacyChannelEntity()
        assertTrue(legacy.catchup)
        assertEquals(7, legacy.catchupDays)
        assertEquals(r.sources[0].streamUrl, legacy.streamUrl) // adapter uses the selected source row
    }

    @Test
    fun `logical entity adapter keeps logical id, epg and widest archive for core readers`() {
        val r = row(source(101, catchup = false), source(102, catchup = true, catchupDays = 5))
        val entity = r.toLogicalEntity()
        assertEquals(11L, entity.id)
        assertEquals("n:sky cinema", entity.identityKey)
        assertEquals("Sky Cinema", entity.name)
        assertEquals(42, entity.number)
        assertTrue(entity.catchup)
        assertEquals(5, entity.catchupDays)
    }

    @Test
    fun `playback adapter opens the planner source while keeping the logical channel id`() {
        val r = row(source(101), source(102, playlist = 4))
        val resolved = ResolvedLiveSource(
            channelId = 11L,
            sourceRowId = 102L,
            sourceId = 4L,
            providerName = "Playlist 4",
            url = "http://resolved.test/102.m3u8",
            httpHeaders = "X-Test: 1",
            catchup = true,
            catchupDays = 3,
        )
        val adapter = r.playbackAdapter(resolved, r.sources[1])
        assertEquals(102L, adapter.id)
        assertEquals(11L, adapter.channelId)
        assertEquals(4L, adapter.sourceId)
        assertEquals("Sky Cinema", adapter.name)
        assertEquals(42, adapter.number)
        assertEquals("http://example.test/102.ts", adapter.streamUrl)
        assertEquals("X-Test: 1", adapter.httpHeaders)
    }

    @Test
    fun `quality tags come from provider marks`() {
        val s = source(101, name = "Sky Cinema ᴴᴰ")
        assertTrue("HD" in s.qualityTags)
        assertEquals("Playlist 3", s.sourceLabel)
    }

    @Test
    fun `category lock checks cover every logical category of the row`() {
        val r = row(source(101), categories = setOf(7L, 9L))
        assertTrue(r.hasSealedCategory(setOf(9L)))
        assertFalse(r.hasSealedCategory(setOf(3L)))
        assertTrue(r.allCategoriesUnreachable(setOf(7L, 9L, 11L)))
        assertFalse(r.allCategoriesUnreachable(setOf(7L)))
        assertFalse(row(source(101), categories = emptySet()).allCategoriesUnreachable(setOf(7L)))
    }
}
