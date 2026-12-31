package tv.own.owntv.features.epg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.database.entity.EpgProgrammeEntity
import tv.own.owntv.core.live.CatchupWindow
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource

class GuideLogicalTest {

    private fun prog(id: Long, start: Long, stop: Long, title: String = "P$id") =
        EpgProgrammeEntity(id = id, sourceId = 1, epgChannelId = "guide.ch", startMs = start, stopMs = stop, title = title)

    private fun row(catchup: Boolean = true, catchupDays: Int = 7) = LiveChannelRow(
        channel = LiveChannelRef(channelId = 11, identityKey = "n:news", name = "News"),
        sources = listOf(LiveSource(sourceRowId = 1, channelId = 11, sourceId = 1, name = "S1", streamUrl = "http://x/1.ts")),
        catchUpAvailable = catchup,
        catchUpDays = catchupDays,
    )

    @Test
    fun `guide current and next follow programme bounds`() {
        val rows = listOf(prog(1, 0, 100), prog(2, 100, 200), prog(3, 300, 400))
        assertEquals(1L, guideProgrammeAt(rows, 50)?.id)
        assertEquals(2L, guideProgrammeAt(rows, 100)?.id)
        assertNull(guideProgrammeAt(rows, 250))
        assertEquals(3L, guideNextProgramme(rows, 200)?.id)
        assertEquals(2L, guideNextProgramme(rows, 50)?.id)
        assertNull(guideNextProgramme(rows, 400))
    }

    @Test
    fun `guide shift prefers the logical channel key over legacy source keys`() {
        val key = CustomizeKeys.logicalChannelKey("n:news")
        val legacy = "7:remote-1"
        val both = SectionCustomizations(epgShifts = mapOf(legacy to "30", key to "-60"))
        assertEquals(-60, guideShiftMinutes(both, listOf(key, legacy), globalMinutes = 0))
        assertEquals(-60, guideShiftOverride(both, listOf(key, legacy)))

        val legacyOnly = SectionCustomizations(epgShifts = mapOf(legacy to "30"))
        assertEquals(30, guideShiftMinutes(legacyOnly, listOf(key, legacy), globalMinutes = 0))
        assertEquals(30, guideShiftOverride(legacyOnly, listOf(key, legacy)))
        assertNull(guideShiftOverride(SectionCustomizations(), listOf(key, legacy)))
        assertEquals(15, guideShiftMinutes(SectionCustomizations(), listOf(key), globalMinutes = 15))
    }

    @Test
    fun `guide catch-up uses the logical row archive capability and window`() {
        val now = 10L * 24 * 3600 * 1000
        val day = 24L * 3600 * 1000
        val archive = row(catchup = true, catchupDays = 7)
        assertTrue(CatchupWindow.canReplay(archive, now - 3 * day, now))
        assertFalse(CatchupWindow.canReplay(archive, now - 8 * day, now))
        assertFalse(CatchupWindow.canReplay(row(catchup = false, catchupDays = 7), now - day, now))
    }
}
