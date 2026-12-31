package tv.own.owntv.features.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.home.HeroItem
import tv.own.owntv.core.home.HomeFeedReader
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource

class HomeLogicalTest {

    private fun logicalRow(id: Long = 21) = LiveChannelRow(
        channel = LiveChannelRef(
            channelId = id,
            identityKey = "n:news",
            name = "News One",
            number = 101,
            logoUrl = "https://logo/news.png",
        ),
        sources = listOf(
            LiveSource(sourceRowId = 501, channelId = id, sourceId = 9, name = "News One", streamUrl = "http://x/501.ts"),
        ),
        selectedPreviewSource = LiveSource(sourceRowId = 501, channelId = id, sourceId = 9, name = "News One", streamUrl = "http://x/501.ts"),
        epgChannelId = "news.one",
        catchUpAvailable = true,
        catchUpDays = 5,
    )

    @Test
    fun `live hero binds to the logical row id and metadata`() {
        val sourceRow = ChannelEntity(
            id = 501, channelId = 21, sourceId = 9, name = "Old name", streamUrl = "http://x/501.ts", number = 1,
        )
        val hero = HeroItem.LiveHero(channel = sourceRow, watchedAt = 123)
        val bound = bindLogicalHero(hero, logicalRow()) as HeroItem.LiveHero

        assertEquals(21L, bound.channel.id)
        assertEquals(21L, bound.channel.channelId)
        assertEquals("News One", bound.channel.name)
        assertEquals(101, bound.channel.number)
        assertEquals("http://x/501.ts", bound.channel.streamUrl)
        assertEquals(123, bound.watchedAt)
        assertEquals(21L, homeLogicalChannelId(bound.channel))
    }

    @Test
    fun `guide slice content is keyed by logical channel rows`() {
        val empty = HomeFeedReader.LogicalGuideSliceState()
        assertTrue(!empty.hasContent)
        assertTrue(HomeFeedReader.LogicalGuideSliceState(channels = listOf(logicalRow())).hasContent)
    }
}
