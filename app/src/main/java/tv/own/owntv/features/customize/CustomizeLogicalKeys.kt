package tv.own.owntv.features.customize

import tv.own.owntv.core.customize.ChannelKeyResolver
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.database.entity.ChannelSourceEntity
import tv.own.owntv.core.database.entity.LogicalChannelEntity
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.features.live.customizationKeys
import tv.own.owntv.features.live.identityKey

/** The full-split customization key for a logical channel row: `ch:<identityKey>`. */
fun logicalCustomizeKey(row: LiveChannelRow): String = CustomizeKeys.logicalChannelKey(row.identityKey)

/**
 * The logical `ch:` key plus every legacy source/variant alias for a logical channel and its source
 * rows. Core's logical customCategoryMemberKeys only returns `ch:` keys, so deleting a custom category
 * still expands the aliases here to restore items moved out of provider folders by old keys.
 */
fun logicalChannelCustomizationKeys(
    channel: LogicalChannelEntity,
    sources: List<ChannelSourceEntity>,
): Set<String> = buildSet {
    add(CustomizeKeys.logicalChannel(channel))
    sources.forEach { source ->
        add(CustomizeKeys.source(source))
        add(CustomizeKeys.channel(source))
    }
}

/** Rename for a logical row: logical `ch:` first, then source variant/legacy fallbacks, else its DB name. */
fun SectionCustomizations.logicalDisplayName(row: LiveChannelRow): String =
    row.customizationKeys().firstNotNullOfOrNull { itemNames[it] } ?: row.channel.name

/** Rename for a logical row with the provider's own name as the fallback (Customize items screen). */
fun SectionCustomizations.logicalDisplayName(row: LiveChannelRow, originalName: String): String =
    row.customizationKeys().firstNotNullOfOrNull { itemNames[it] } ?: originalName

/** Hidden state for a logical row, considering the logical key and its source variant/legacy keys. */
fun SectionCustomizations.logicalHidden(row: LiveChannelRow): Boolean =
    row.customizationKeys().any { it in hiddenItems }

/** Whether any stored rename targets this logical row (logical or legacy/source keys). */
fun SectionCustomizations.logicalRenamed(row: LiveChannelRow): Boolean =
    row.customizationKeys().any { it in itemNames }

/**
 * The playlist a legacy (`<sourceId>:<tail>`) or variant (`v:<sourceId>:<tail>`) customization key
 * belongs to, or null for logical/custom keys. Logical `ch:` keys are resolved through the logical
 * channel's sources instead.
 */
fun customizationKeySourceId(key: String): Long? = when {
    key.startsWith(ChannelKeyResolver.VARIANT_PREFIX) ->
        key.removePrefix(ChannelKeyResolver.VARIANT_PREFIX).substringBefore(':').toLongOrNull()
    key.startsWith(ChannelKeyResolver.LOGICAL_PREFIX) || CustomizeKeys.isCustom(key) -> null
    else -> key.substringBefore(':').toLongOrNull()
}

/** Whether a key is directly owned by one of [sourceIds] without a logical lookup. */
fun isCustomizationKeyOwnedBy(key: String, sourceIds: Set<Long>): Boolean =
    customizationKeySourceId(key)?.let { it in sourceIds } == true

/**
 * Orders logical rows the same way the browse queries and [tv.own.owntv.core.live.LogicalChannelRepository]
 * do: rows with a saved manual position keep their place (slot-corrected like the SQL queries), and
 * the rest follow in the order they were read.
 */
fun <T> orderLogicalByManualPositions(
    rows: List<T>,
    positions: Map<Long, Int>,
    idOf: (T) -> Long,
): List<T> {
    if (positions.isEmpty()) return rows
    data class Slot(val row: T, val slot: Int, val group: Int, val tie: Int)

    val moved = rows.filter { idOf(it) in positions }
        .sortedWith(compareBy({ positions.getValue(idOf(it)) }, { idOf(it) }))
        .mapIndexed { index, row ->
            val pos = positions.getValue(idOf(row))
            Slot(row, pos - index, group = 0, tie = pos)
        }
    val rest = rows.filter { idOf(it) !in positions }
        .mapIndexed { index, row -> Slot(row, index, group = 1, tie = 0) }
    return (moved + rest).sortedWith(compareBy({ it.slot }, { it.group }, { it.tie })).map { it.row }
}
