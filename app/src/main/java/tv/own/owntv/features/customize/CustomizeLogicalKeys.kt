package tv.own.owntv.features.customize

import tv.own.owntv.core.customize.ChannelKeyResolver
import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.live.LogicalCustomizeRow
import tv.own.owntv.features.live.customizationKeys

/**
 * Pure mapping from Core's logical customize snapshot row to one Customize items-screen row.
 *
 * - key is the stable logical `ch:<identityKey>`; itemId is the logical channel id.
 * - originalName is the provider's base name (`originalName`, falling back to the row name when
 *   Core has no base-name value — a Core gap: a renamed row with a null originalName falls back to
 *   the customized display name).
 * - displayName is the already-customized row name from the Core read model.
 * - hidden uses [LogicalCustomizeRow.hiddenKeys] (item-only hide keys) rather than
 *   [LogicalCustomizeRow.hidden], which also folds in hidden/sealed categories; the items screen
 *   must keep showing category-hidden rows and only mark item-level hides.
 * - renamed checks every logical/variant/legacy key this row answers to.
 * - fromLinkedFolder is scoped to the current custom category's linked folders, because Core's
 *   `linkedFolderIds` is the union of linked folders across all custom categories.
 */
fun logicalCustomizeItemRow(
    entry: LogicalCustomizeRow,
    contextKey: String,
    isCustomContext: Boolean,
    cust: SectionCustomizations,
): CustomizeItemRow {
    val channel = entry.row.channel
    return CustomizeItemRow(
        key = CustomizeKeys.logicalChannel(channel),
        itemId = channel.channelId,
        originalName = channel.originalName ?: channel.name,
        displayName = channel.name,
        hidden = entry.hiddenKeys.isNotEmpty(),
        renamed = entry.row.customizationKeys().any { it in cust.itemNames },
        fromLinkedFolder = isCustomContext &&
            entry.linkedFolderIds.any { it in cust.foldersOf(contextKey).toSet() },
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
