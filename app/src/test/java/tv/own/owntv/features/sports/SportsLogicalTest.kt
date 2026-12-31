package tv.own.owntv.features.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.sports.ChannelFacets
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
        assertEquals(301L, option.eligibleSource()?.sourceRowId)
        assertNull(option.playbackSourceRowId(sourceIds = setOf(99)))
    }

    @Test
    fun `playback source falls back to an eligible source when none is selected or selected is disabled`() {
        val first = source(rowId = 301, sourceId = 6)
        val disabled = source(rowId = 303, sourceId = 8, enabled = false)
        assertEquals(301L, option(selected = null, sources = listOf(first)).playbackSourceRowId())
        assertEquals(301L, option(selected = disabled, sources = listOf(first, disabled)).playbackSourceRowId())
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
    fun `reminder boundary uses logical channel id and selected source guide binding`() {
        val selected = source(rowId = 302, sourceId = 7, providerName = "Arena Provider", epg = "arena.selected")
        val option = option(selected = selected, sources = listOf(source(rowId = 301), selected))
        val reminder = option.toReminderWatchOption()

        assertEquals(44L, reminder.channel.id)
        assertEquals(44L, reminder.channel.channelId)
        assertEquals("arena.selected", reminder.channel.epgChannelId)
        assertEquals(option.facets.name, reminder.facets.name)
        assertEquals(option.facets.name, reminder.channel.name)
        assertTrue(reminder.channel.id != selected.sourceRowId)
        assertEquals(option.tier, reminder.tier)
        assertEquals(option.guideTitle, reminder.guideTitle)
    }

    @Test
    fun `reminder boundary falls back to logical guide binding when no source is selected`() {
        val option = option(selected = null, sources = emptyList())
        val reminder = option.toReminderWatchOption()
        assertEquals(44L, reminder.channel.id)
        assertEquals("arena", reminder.channel.epgChannelId)
        assertEquals(ChannelFacets.of("Arena HD").name, reminder.facets.name)
    }

    @Test
    fun `match focus prefers a remembered watch only while find is enabled`() {
        assertEquals(MatchFocus.WATCH, initialMatchFocus(canFind = true, remembered = true))
        assertEquals(MatchFocus.FIND, initialMatchFocus(canFind = true, remembered = false))
        assertEquals(MatchFocus.TIMELINE, initialMatchFocus(canFind = false, remembered = true))
        assertEquals(MatchFocus.TIMELINE, initialMatchFocus(canFind = false, remembered = false))
    }
}
