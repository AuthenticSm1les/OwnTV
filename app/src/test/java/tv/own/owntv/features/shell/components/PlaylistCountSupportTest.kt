package tv.own.owntv.features.shell.components

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistCountSupportTest {
    @Test
    fun `playlist count deduplicates logical channel ids`() {
        assertEquals(2, distinctLogicalChannelCount(listOf(11L, 11L, 42L)))
        assertEquals(0, distinctLogicalChannelCount(emptyList()))
    }
}
