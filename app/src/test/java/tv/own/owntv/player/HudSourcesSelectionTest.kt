package tv.own.owntv.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure Sources-dialog selection/availability rules shared by the HUD entry and the popup. */
class HudSourcesSelectionTest {

    private fun item(
        id: Long,
        playing: Boolean = false,
        pinned: Boolean = false,
        enabled: Boolean = true,
    ) = HudSourceItem(
        id = id,
        title = "Playlist $id",
        pinned = pinned,
        playing = playing,
        enabled = enabled,
    )

    @Test
    fun `single enabled source has no HUD sources choice or selected auto competition`() {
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
    fun `only the playing source is selected while a pin is a separate marker`() {
        val rows = listOf(item(101, playing = true), item(102, pinned = true))
        assertTrue(rows.hasSourceChoice())
        assertEquals(101L, rows.selectedSourceId())
        assertFalse(rows[1].playing)
        assertTrue(rows[1].pinned)
    }

    @Test
    fun `disabled sources do not count as a choice`() {
        val rows = listOf(item(101, playing = true), item(102, enabled = false))
        assertFalse(rows.hasSourceChoice())
        assertEquals(101L, rows.selectedSourceId())
    }
}
