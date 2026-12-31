package tv.own.owntv.features.shell

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.core.categorylock.sealedTileIndicesMulti
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.player.MultiviewTile

class SealedPlaybackEffectTest {

    private fun logicalTile(channelId: Long) = MultiviewTile(
        channelRef = LiveChannelRef(channelId = channelId, identityKey = "n:$channelId", name = "C$channelId"),
    )

    private fun legacyTile(categoryId: Long) = MultiviewTile(
        channel = ChannelEntity(id = 9, sourceId = 1, name = "Old", streamUrl = "http://x/9.ts", categoryId = categoryId),
    )

    @Test
    fun `tile category sets keep every logical category and only seal matching tiles`() {
        val sets = tileCategorySets(
            listOf(
                logicalTile(10),
                logicalTile(11),
                logicalTile(12),
                legacyTile(30),
                MultiviewTile(),
            ),
            categoriesOf = { id ->
                when (id) {
                    10L -> setOf(7L, 9L)
                    11L -> setOf(8L)
                    else -> emptySet()
                }
            },
        )
        assertEquals(listOf(setOf(7L, 9L), setOf(8L), emptySet(), emptySet(), emptySet()), sets)
        // Tile 0 is sealed by its second category 9; legacy-only tile 3 is not consulted.
        assertEquals(listOf(0), sealedTileIndicesMulti(sets, setOf(9L, 30L)))
        assertEquals(emptyList<Int>(), sealedTileIndicesMulti(sets, setOf(99L)))
    }

    @Test
    fun `logical tile with no remembered categories does not fall back to legacy source category`() {
        val sets = tileCategorySets(
            listOf(
                MultiviewTile(
                    channel = ChannelEntity(id = 9, sourceId = 1, name = "Old", streamUrl = "http://x/9.ts", categoryId = 44),
                    channelRef = LiveChannelRef(channelId = 10, identityKey = "n:10", name = "C10"),
                ),
            ),
            categoriesOf = { emptySet() },
        )
        assertEquals(listOf(emptySet<Long>()), sets)
    }
}
