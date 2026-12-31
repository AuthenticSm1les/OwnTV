package tv.own.owntv.features.customize

import tv.own.owntv.core.customize.ChannelKeyResolver
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.live.LogicalCustomizeRow

/**
 * Pure mapping from Core's logical customize snapshot row to one Customize items-screen row.
 *
 * - key is the stable logical `ch:<identityKey>`; itemId is the logical channel id.
 * - originalName is Core's base (provider/original) name, displayName is the customized name and
 *   renamed is resolved by Core from those two values.
 * - hidden is item-level only; categoryHidden and sealed are carried separately so the items screen
 *   keeps listing category-hidden/sealed rows without treating them as item-hidden.
 * - fromLinkedFolder asks Core whether the row follows the current custom category's linked folders.
 */
fun logicalCustomizeItemRow(
    entry: LogicalCustomizeRow,
    contextKey: String,
    isCustomContext: Boolean,
): CustomizeItemRow {
    val channel = entry.row.channel
    return CustomizeItemRow(
        key = CustomizeKeys.logicalChannel(channel),
        itemId = channel.channelId,
        originalName = entry.baseName,
        displayName = entry.displayName,
        hidden = entry.hidden,
        renamed = entry.renamed,
        categoryHidden = entry.categoryHidden,
        sealed = entry.sealed,
        fromLinkedFolder = isCustomContext && entry.isLinkedInCustom(contextKey),
    )
}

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
