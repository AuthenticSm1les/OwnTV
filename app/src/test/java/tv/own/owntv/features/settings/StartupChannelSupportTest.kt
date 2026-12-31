package tv.own.owntv.features.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.settings.StartupChannelRef

class StartupChannelSupportTest {

    private fun row(channelId: Long = 88L, sourceId: Long = 7L, remoteId: String = "stream-42") = LiveChannelRow(
        channel = LiveChannelRef(
            channelId = channelId,
            identityKey = "n:news",
            name = "News HD",
            number = 4,
            primarySourceId = sourceId,
        ),
        sources = listOf(
            LiveSource(
                sourceRowId = 501,
                channelId = channelId,
                sourceId = sourceId,
                name = "News HD",
                remoteId = remoteId,
                streamUrl = "http://x/501.ts",
            ),
        ),
        selectedPreviewSource = LiveSource(
            sourceRowId = 501,
            channelId = channelId,
            sourceId = sourceId,
            name = "News HD",
            remoteId = remoteId,
            streamUrl = "http://x/501.ts",
        ),
    )

    @Test
    fun `logical startup reference keeps legacy fields and stores the logical id in itemId`() {
        val ref = row().toStartupChannelRef()!!
        assertEquals(7L, ref.sourceId)
        assertEquals("stream-42", ref.remoteId)
        assertEquals("News HD", ref.name)
        assertEquals(88L, ref.itemId)
    }

    @Test
    fun `startup reference matches logical row by logical id or legacy source fields`() {
        val row = row()
        assertTrue(row.toStartupChannelRef()!!.matchesStartupRow(row))
        val legacyRef = StartupChannelRef(sourceId = 7L, remoteId = "stream-42", name = "Old news", itemId = 999L)
        assertTrue(legacyRef.matchesStartupRow(row))
        val otherRef = StartupChannelRef(sourceId = 8L, remoteId = "stream-43", name = "Other", itemId = 99L)
        assertFalse(otherRef.matchesStartupRow(row))
    }

    @Test
    fun `startup reference serialization keeps logical itemId`() {
        val ref = row().toStartupChannelRef()!!
        val restored = StartupChannelRef.fromJson(ref.toJson().toString())
        assertEquals(ref, restored)
    }
}
