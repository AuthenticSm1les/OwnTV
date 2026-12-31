package tv.own.owntv.features.epg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.database.entity.ChannelSourceEntity
import tv.own.owntv.core.database.entity.EpgProgrammeEntity

class GuideLogicalTest {

    private fun prog(id: Long, start: Long, stop: Long, title: String = "P$id") =
        EpgProgrammeEntity(id = id, sourceId = 1, epgChannelId = "guide.ch", startMs = start, stopMs = stop, title = title)

    private fun source(id: Long, catchup: Boolean = false, enabled: Boolean = true) =
        ChannelSourceEntity(id = id, channelId = 11, sourceId = 1, name = "S$id", streamUrl = "http://x/$id.ts", catchup = catchup, enabled = enabled)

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
    fun `archive guide fill picks first enabled catchup source else primary fallback`() {
        val primary = source(1)
        val archive = source(2, catchup = true)
        val disabledArchive = source(3, catchup = true, enabled = false)
        assertEquals(2L, archiveSourceFor(listOf(disabledArchive, primary, archive), primarySourceId = 1)?.id)
        assertEquals(1L, archiveSourceFor(listOf(disabledArchive, primary), primarySourceId = 1)?.id)
        assertEquals(1L, archiveSourceFor(listOf(disabledArchive, primary), primarySourceId = 99)?.id)
        assertEquals(null, archiveSourceFor(emptyList(), primarySourceId = null))
    }
}
