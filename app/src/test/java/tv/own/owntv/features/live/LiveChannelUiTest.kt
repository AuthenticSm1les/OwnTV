package tv.own.owntv.features.live

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.model.ResolvedLiveSource
import tv.own.owntv.core.model.TunePlan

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
    fun `display channel keeps the logical identity and display metadata`() {
        val r = row(source(101, playlist = 3), source(102, playlist = 4), categories = setOf(7L))
        val display = r.toDisplayChannel()
        assertEquals(11L, display.id)
        assertEquals(11L, display.channelId)
        assertEquals("Sky Cinema", display.name)
        assertEquals(42, display.number)
        assertEquals("http://example.test/101.ts", display.streamUrl)
        assertEquals(7L, display.categoryId)
    }

    @Test
    fun `display channel carries the widest archive across active sources`() {
        val r = row(source(101, catchup = false), source(102, catchup = true, catchupDays = 7))
        assertTrue(r.catchup)
        assertEquals(7, r.catchupDays)
        val display = r.toDisplayChannel()
        assertTrue(display.catchup)
        assertEquals(7, display.catchupDays)
    }

    @Test
    fun `display logo falls back from channel logo to primary source logo`() {
        val channelLogo = row(source(101)).copy(channel = row(source(101)).channel.copy(logoUrl = "https://logo/channel.png"))
        assertEquals("https://logo/channel.png", channelLogo.displayLogoUrl)

        val sourceLogo = row(source(101).copy(logoUrl = "https://logo/source.png"))
        assertEquals("https://logo/source.png", sourceLogo.displayLogoUrl)
    }

    @Test
    fun `timeshift ref carries the widest archive across active sources`() {
        val r = row(source(101, catchup = false), source(102, catchup = true, catchupDays = 7))
        val ref = r.timeshiftRef()
        assertEquals(11L, ref.channelId)
        assertTrue(ref.catchup)
        assertEquals(7, ref.catchupDays)
    }

    @Test
    fun `logical preview source row prefers the chosen candidate else the first candidate`() {
        val first = ResolvedLiveSource(
            channelId = 11L, sourceRowId = 101L, sourceId = 3L, url = "http://resolved.test/101.m3u8",
        )
        val chosen = ResolvedLiveSource(
            channelId = 11L, sourceRowId = 102L, sourceId = 4L, url = "http://resolved.test/102.m3u8",
            httpHeaders = "X-Test: 1",
        )
        assertEquals(102L, previewSourceRowId(TunePlan(11L, listOf(first, chosen), chosen = chosen)))
        assertEquals(101L, previewSourceRowId(TunePlan(11L, listOf(first, chosen), chosen = null)))
        assertEquals(null, previewSourceRowId(TunePlan(11L, emptyList(), chosen = null)))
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
