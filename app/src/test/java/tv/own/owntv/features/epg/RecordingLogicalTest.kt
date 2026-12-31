package tv.own.owntv.features.epg

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.core.database.entity.EpgProgrammeEntity
import tv.own.owntv.core.database.entity.LogicalChannelEntity
import tv.own.owntv.core.model.LiveSource

class RecordingLogicalTest {

    @Test
    fun `scheduled guide recording binds the logical channel and chosen source row`() {
        val channel = LogicalChannelEntity(
            id = 77,
            identityKey = "n:sky news",
            identityBase = "n:sky news",
            name = "Sky News",
            originalName = "UK| Sky News",
            logoUrl = "https://logo/ch.png",
            epgChannelId = "sky.news",
        )
        val source = LiveSource(
            sourceRowId = 901,
            channelId = 77,
            sourceId = 4,
            playlistName = "Main",
            name = "Sky News HD",
            logoUrl = "https://logo/source.png",
            streamUrl = "http://provider/901.ts",
            epgChannelId = "sky.news.hd",
            httpHeaders = "User-Agent: Test",
            catchup = true,
            catchupDays = 7,
        )
        val programme = EpgProgrammeEntity(
            id = 5, sourceId = 1, epgChannelId = "sky.news.hd", startMs = 1_000, stopMs = 4_600,
            title = "Evening News", description = "The day's headlines",
        )

        val row = logicalProgrammeRecording(
            profileId = 3,
            channel = channel,
            source = source,
            programme = programme,
            startMs = 900,
            stopMs = 4_700,
        )

        assertEquals(3, row.profileId)
        assertEquals(77, row.channelId)
        assertEquals(901, row.channelSourceId)
        assertEquals(4, row.sourceId)
        assertEquals("Sky News", row.channelName)
        assertEquals("https://logo/source.png", row.channelIconUrl)
        assertEquals("sky.news.hd", row.epgChannelId)
        assertEquals("http://provider/901.ts", row.streamUrl)
        assertEquals("User-Agent: Test", row.httpHeaders)
        assertEquals("Evening News", row.title)
        assertEquals("The day's headlines", row.description)
        assertEquals(1_000, row.programmeStartMs)
        assertEquals(4_600, row.programmeStopMs)
        assertEquals(900, row.startMs)
        assertEquals(4_700, row.stopMs)
    }
}
