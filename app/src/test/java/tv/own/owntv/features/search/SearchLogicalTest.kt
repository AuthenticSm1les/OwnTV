package tv.own.owntv.features.search

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.core.content.SearchReader
import tv.own.owntv.core.database.entity.EpgProgrammeEntity
import tv.own.owntv.core.database.entity.MovieEntity
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.features.live.id

class SearchLogicalTest {

    private fun channel(id: Long, name: String) = LiveChannelRow(
        channel = LiveChannelRef(channelId = id, identityKey = "n:${name.lowercase()}", name = name),
    )

    private fun prog(id: Long, title: String) =
        EpgProgrammeEntity(id = id, sourceId = 1, epgChannelId = "guide", startMs = 10, stopMs = 20, title = title)

    @Test
    fun `logical search results dedupe channels and programmes by logical identity`() {
        val ch = channel(11, "News")
        val duplicateCh = channel(11, "News HD")
        val p = prog(50, "Headlines")
        val sameProgrammeOtherSource = prog(50, "Headlines")
        val other = channel(12, "Sport")

        val results = SearchReader.LogicalSearchResults(
            channels = listOf(ch, duplicateCh, other),
            programmes = listOf(
                SearchReader.LogicalProgrammeSearchResult(p, ch),
                SearchReader.LogicalProgrammeSearchResult(sameProgrammeOtherSource, ch),
                SearchReader.LogicalProgrammeSearchResult(prog(51, "Match"), other),
            ),
        ).deduped()

        assertEquals(listOf(11L, 12L), results.channels.map { it.id })
        assertEquals(2, results.programmes.size)
        assertEquals(listOf(50L, 51L), results.programmes.map { it.programme.id })
        assertEquals(listOf(11L, 12L), results.programmes.map { it.channel.id })
    }
}
