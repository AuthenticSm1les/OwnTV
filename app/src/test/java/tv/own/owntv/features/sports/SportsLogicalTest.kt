package tv.own.owntv.features.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.sports.ChannelFacets
import tv.own.owntv.core.sports.GuideSport
import tv.own.owntv.core.sports.LogicalGuideSportItem
import tv.own.owntv.core.sports.LogicalWatchList
import tv.own.owntv.core.sports.LogicalWatchOption
import tv.own.owntv.core.sports.WatchFilter
import tv.own.owntv.core.sports.WatchTier

class SportsLogicalTest {

    private fun source(
        rowId: Long = 301,
        sourceId: Long = 6,
        name: String = "Arena HD",
        providerName: String? = "Arena Provider",
        epg: String? = "arena.hd",
        enabled: Boolean = true,
    ) = LiveSource(
        sourceRowId = rowId, channelId = 44, sourceId = sourceId, name = name, providerName = providerName,
        streamUrl = "http://x/$rowId.ts", epgChannelId = epg, catchup = true, catchupDays = 4, categoryId = 12,
        enabled = enabled,
    )

    private fun channel() = LiveChannelRef(
        channelId = 44, identityKey = "n:arena", name = "Arena Sports", number = 55,
        logoUrl = "https://logo/arena.png", epgChannelId = "arena",
    )

    private fun option(
        selected: LiveSource? = null,
        sources: List<LiveSource> = listOf(source()),
        facets: ChannelFacets = ChannelFacets.of("Arena HD"),
    ) = LogicalWatchOption(
        channel = channel(),
        tier = WatchTier.GUIDE,
        guideTitle = "Frankfurt v Köln",
        sources = sources,
        selectedSource = selected,
        facets = facets,
    )

    @Test
    fun `playback source prefers selected source over the first eligible one`() {
        val pinned = source(rowId = 302, sourceId = 7, name = "Arena Backup", epg = "arena.backup")
        val first = source(rowId = 301, sourceId = 6)
        // eligibleSource() would pick the first row; selectedSource is the planner's chosen binding.
        val option = option(selected = pinned, sources = listOf(first, pinned))

        assertEquals(302L, option.playbackSourceRowId())
        assertEquals(302L, option.playbackSourceRowId(sourceIds = setOf(7)))
        // Core's eligibleSource() now also prefers the selected source.
        assertEquals(302L, option.eligibleSource()?.sourceRowId)
        assertNull(option.playbackSourceRowId(sourceIds = setOf(99)))
    }

    @Test
    fun `playback source falls back to an eligible source when none is selected or selected is disabled`() {
        val first = source(rowId = 301, sourceId = 6)
        val disabled = source(rowId = 303, sourceId = 8, enabled = false)
        val stale = source(rowId = 999, sourceId = 9)
        assertEquals(301L, option(selected = null, sources = listOf(first)).playbackSourceRowId())
        assertEquals(301L, option(selected = disabled, sources = listOf(first, disabled)).playbackSourceRowId())
        assertEquals(301L, option(selected = stale, sources = listOf(first)).playbackSourceRowId())
    }

    @Test
    fun `filter accepts logical option by facets and any eligible source playlist`() {
        val first = source(rowId = 301, sourceId = 6)
        val second = source(rowId = 302, sourceId = 7)
        val option = option(selected = first, sources = listOf(first, second), facets = ChannelFacets.of("Arena HD"))
        val filter = WatchFilter(sourceIds = setOf(7))
        assertTrue(filter.accepts(option))

        val list = LogicalWatchList.of(listOf(option), WatchFilter(), preferredLanguages = listOf("EN"))
        assertEquals(1, list.shown.size)
        assertEquals(44L, list.shown.single().channel.channelId)
        assertEquals(mapOf(6L to 1, 7L to 1), list.sourceCounts)
    }

    @Test
    fun `sport on channels card maps logical item and option display fields`() {
        val selected = source(rowId = 302, sourceId = 7, name = "Arena Backup", providerName = "Arena Provider")
        val first = option(selected = selected, sources = listOf(source(rowId = 301), selected))
        val second = option(selected = null, sources = listOf(source(rowId = 303, sourceId = 9)), facets = ChannelFacets.of("Arena 2"))
        val item = LogicalGuideSportItem(
            sport = GuideSport.HANDBALL,
            title = "THW Kiel – SC Magdeburg",
            startMs = 1_000,
            stopMs = 2_000,
            channels = listOf(first, second),
        )

        val card = item.onChannelsCard()
        assertEquals(GuideSport.HANDBALL, card?.sport)
        assertEquals("THW Kiel – SC Magdeburg", card?.title)
        assertEquals(1_000L, card?.startMs)
        assertEquals(2_000L, card?.stopMs)
        assertEquals(first.channel, card?.channel?.channel)
        assertEquals(listOf(first, second), card?.channels)
        assertEquals(first.facets.name, first.sportChannelName())
        assertEquals("https://logo/arena.png", first.sportChannelLogoUrl())
        assertNull(item.copy(channels = emptyList()).onChannelsCard())

        val unnamed = option(
            selected = source(rowId = 304, sourceId = 10),
            facets = ChannelFacets.of(""),
        )
        assertEquals("Arena Sports", unnamed.sportChannelName())
        val noLogo = option(selected = source(rowId = 305, sourceId = 11)).let { o ->
            o.copy(channel = o.channel.copy(logoUrl = null), selectedSource = o.selectedSource?.copy(logoUrl = "https://source/logo.png"))
        }
        assertEquals("https://source/logo.png", noLogo.sportChannelLogoUrl())
    }

    @Test
    fun `match focus prefers a remembered watch only while find is enabled`() {
        assertEquals(MatchFocus.WATCH, initialMatchFocus(canFind = true, remembered = true))
        assertEquals(MatchFocus.FIND, initialMatchFocus(canFind = true, remembered = false))
        assertEquals(MatchFocus.TIMELINE, initialMatchFocus(canFind = false, remembered = true))
        assertEquals(MatchFocus.TIMELINE, initialMatchFocus(canFind = false, remembered = false))
    }
}
