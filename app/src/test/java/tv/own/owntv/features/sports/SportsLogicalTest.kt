package tv.own.owntv.features.sports

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.sports.ChannelFacets
import tv.own.owntv.core.sports.WatchOption
import tv.own.owntv.core.sports.WatchTier

class SportsLogicalTest {

    private fun source() = LiveSource(
        sourceRowId = 301, channelId = 44, sourceId = 6, name = "Arena HD", streamUrl = "http://x/301.ts",
        epgChannelId = "arena.hd", catchup = true, catchupDays = 4, categoryId = 12,
    )

    private fun row() = LiveChannelRow(
        channel = LiveChannelRef(
            channelId = 44, identityKey = "n:arena", name = "Arena Sports", number = 55,
            logoUrl = "https://logo/arena.png", epgChannelId = "arena",
        ),
        sources = listOf(source()),
        selectedPreviewSource = source(),
        epgChannelId = "arena",
        catchUpAvailable = true,
        catchUpDays = 4,
        categories = setOf(12),
    )

    @Test
    fun `watch option resolves its logical channel and keeps the source row binding`() {
        val sourceRow = ChannelEntity(
            id = 301, channelId = 44, sourceId = 6, name = "Arena", streamUrl = "http://x/301.ts",
            remoteId = "r301", categoryId = 12,
        )
        val option = WatchOption(channel = sourceRow, tier = WatchTier.GUIDE, facets = ChannelFacets.of("Arena"))

        assertEquals(44L, option.logicalChannelId())

        val enriched = row().enrichSportsChannel(option.channel)
        assertEquals(44L, enriched.channelId)
        assertEquals(301L, enriched.id)
        assertEquals("Arena Sports", enriched.name)
        assertEquals(55, enriched.number)
        assertEquals("https://logo/arena.png", enriched.logoUrl)
        assertEquals("http://x/301.ts", enriched.streamUrl)
        assertEquals("r301", enriched.remoteId)
        assertEquals(6L, enriched.sourceId)
        assertEquals(true, enriched.catchup)
        assertEquals(4, enriched.catchupDays)
    }

    @Test
    fun `source row without logical owner still resolves its own id`() {
        val unassigned = ChannelEntity(id = 77, sourceId = 2, name = "X", streamUrl = "http://x/77.ts")
        assertEquals(77L, logicalChannelId(unassigned))
    }
}
