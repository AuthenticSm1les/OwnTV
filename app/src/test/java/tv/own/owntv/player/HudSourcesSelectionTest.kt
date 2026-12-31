package tv.own.owntv.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure Sources-dialog selection/availability rules shared by the HUD entry and the popup. */
class HudSourcesSelectionTest {

    private fun item(
        id: Long,
        playing: Boolean = false,
        enabled: Boolean = true,
    ) = HudSourceItem(
        id = id,
        title = "Playlist $id",
        playing = playing,
        enabled = enabled,
    )

    @Test
    fun `single enabled source has no HUD sources choice`() {
        val rows = listOf(item(101, playing = true))
        assertFalse(rows.hasSourceChoice())
        assertEquals(101L, rows.selectedSourceId())
    }

    @Test
    fun `two enabled sources offer the HUD sources choice`() {
        val rows = listOf(item(101, playing = true), item(102))
        assertTrue(rows.hasSourceChoice())
    }

    @Test
    fun `only the playing source is selected in a multi-source list`() {
        val rows = listOf(item(101, playing = true), item(102))
        assertTrue(rows.hasSourceChoice())
        assertEquals(101L, rows.selectedSourceId())
        assertFalse(rows[1].playing)
    }

    @Test
    fun `disabled sources do not count as a choice`() {
        val rows = listOf(item(101, playing = true), item(102, enabled = false))
        assertFalse(rows.hasSourceChoice())
        assertEquals(101L, rows.selectedSourceId())
    }

    @Test
    fun `clicking a source row uses that source now and the playing row only closes`() {
        val playing = item(101, playing = true)
        val other = item(102)
        assertNull(playing.useNowOnClick())
        assertEquals(102L, other.useNowOnClick())
    }
}
