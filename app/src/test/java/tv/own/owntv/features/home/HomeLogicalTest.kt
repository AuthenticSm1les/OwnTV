package tv.own.owntv.features.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.home.HeroItem
import tv.own.owntv.core.home.HomeFeedReader
import tv.own.owntv.core.home.homeKey
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.model.toLegacyChannel
import tv.own.owntv.features.live.displayLogoUrl

class HomeLogicalTest {

    private fun source(
        channelId: Long = 21,
        logoUrl: String? = "https://logo/source.png",
        httpHeaders: String? = "X-Test: 1",
    ) = LiveSource(
        sourceRowId = 501,
        channelId = channelId,
        sourceId = 9,
        name = "News One",
        streamUrl = "http://x/501.ts",
        logoUrl = logoUrl,
        httpHeaders = httpHeaders,
    )

    private fun logicalRow(
        id: Long = 21,
        selected: LiveSource = source(channelId = id),
    ) = LiveChannelRow(
        channel = LiveChannelRef(
            channelId = id,
            identityKey = "n:news",
            name = "News One",
            number = 101,
            logoUrl = "https://logo/news.png",
        ),
        sources = listOf(selected),
        selectedPreviewSource = selected,
        epgChannelId = "news.one",
        catchUpAvailable = true,
        catchUpDays = 5,
    )

    private fun logicalHero(id: Long, watchedAt: Long, selectedSource: LiveSource? = source(channelId = id)): HeroItem.LiveHero {
        val row = logicalRow(id, selectedSource ?: source(channelId = id))
        val ref = row.channel
        val channel = ref.toLegacyChannel(source = selectedSource)
        return HeroItem.LiveHero(
            channel = channel,
            watchedAt = watchedAt,
            logicalChannel = ref,
            selectedSource = selectedSource,
            resolvedLogoUrl = selectedSource?.logoUrl ?: ref.logoUrl,
            resolvedEpgChannelId = row.epgChannelId ?: ref.epgChannelId,
            logicalRow = row,
        )
    }

    @Test
    fun `live hero carries core logical fields and keys on the logical channel id`() {
        val selected = source()
        val row = logicalRow(selected = selected)
        val sourceRow = ChannelEntity(
            id = 501, channelId = 21, sourceId = 9, name = "Old name", streamUrl = "http://x/legacy.ts", number = 1,
        )
        val hero = HeroItem.LiveHero(
            channel = sourceRow,
            watchedAt = 123,
            logicalChannel = row.channel,
            selectedSource = selected,
            resolvedLogoUrl = selected.logoUrl,
            resolvedEpgChannelId = row.epgChannelId,
            logicalRow = row,
        )

        assertEquals("live:21", hero.homeKey)
        assertEquals(21L, hero.logicalChannel?.channelId)
        assertEquals("News One", hero.logicalChannel?.name)
        assertEquals(row, hero.logicalRow)
        assertEquals("news.one", hero.resolvedEpgChannelId)
        assertEquals("https://logo/source.png", hero.resolvedLogoUrl)
        assertEquals("https://logo/news.png", hero.logicalRow?.displayLogoUrl)
        assertEquals(9L, hero.sourceId)
        assertEquals("X-Test: 1", hero.httpHeaders)
        assertEquals("http://x/501.ts", hero.streamUrl)
        assertEquals(123L, hero.lastEngagementAt)
    }

    @Test
    fun `merge keeps logical live heroes only and orders by last engagement`() {
        val legacyLive = HeroItem.LiveHero(
            channel = ChannelEntity(id = 21, channelId = 21, sourceId = 9, name = "Legacy", streamUrl = "http://x/legacy.ts"),
            watchedAt = 9_999,
        )
        val merged = mergeHomeHeroes(
            fallbackHeroes = listOf(legacyLive),
            logicalLiveHeroes = listOf(
                logicalHero(id = 1, watchedAt = 100),
                logicalHero(id = 2, watchedAt = 300),
                logicalHero(id = 3, watchedAt = 200),
            ),
        )

        assertEquals(listOf(2L, 3L, 1L), merged.map { (it as HeroItem.LiveHero).logicalChannel?.channelId })
        assertFalse(merged.any { it === legacyLive })
    }

    @Test
    fun `merge caps the hero row at ten items`() {
        val merged = mergeHomeHeroes(
            fallbackHeroes = emptyList(),
            logicalLiveHeroes = (1L..12L).map { logicalHero(id = it, watchedAt = it * 10) },
        )

        assertEquals(10, merged.size)
        assertEquals((12L downTo 3L).toList(), merged.map { (it as HeroItem.LiveHero).logicalChannel?.channelId })
    }

    @Test
    fun `guide slice content is keyed by logical channel rows`() {
        val empty = HomeFeedReader.LogicalGuideSliceState()
        assertTrue(!empty.hasContent)
        assertTrue(HomeFeedReader.LogicalGuideSliceState(channels = listOf(logicalRow())).hasContent)
    }
}
