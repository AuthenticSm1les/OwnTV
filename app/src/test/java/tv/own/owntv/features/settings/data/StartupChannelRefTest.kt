package tv.own.owntv.features.settings.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import tv.own.owntv.core.settings.StartupChannelRef

class StartupChannelRefTest {
    @Test
    fun `stable channel reference survives settings serialization`() {
        val original = StartupChannelRef(
            sourceId = 7L,
            remoteId = "stream-42",
            name = "News HD",
            itemId = -1L,
            channelId = 99L,
            identityKey = "n:news",
        )

        assertEquals(original, StartupChannelRef.fromJson(original.toJson().toString()))
    }

    @Test
    fun `source-less logical channel reference survives settings serialization`() {
        val original = StartupChannelRef(
            sourceId = 0L,
            remoteId = null,
            name = "News HD",
            itemId = -1L,
            channelId = 99L,
            identityKey = "n:news",
        )

        assertEquals(original, StartupChannelRef.fromJson(original.toJson().toString()))
    }

    @Test
    fun `identity-only logical channel reference survives settings serialization`() {
        val original = StartupChannelRef(
            sourceId = 0L,
            remoteId = null,
            name = "News HD",
            itemId = -1L,
            channelId = null,
            identityKey = "n:news",
        )

        assertEquals(original, StartupChannelRef.fromJson(original.toJson().toString()))
    }

    @Test
    fun `invalid startup channel reference is ignored`() {
        assertNull(StartupChannelRef.fromJson(null))
        assertNull(StartupChannelRef.fromJson("{}"))
        assertNull(StartupChannelRef.fromJson("not-json"))
    }
}
