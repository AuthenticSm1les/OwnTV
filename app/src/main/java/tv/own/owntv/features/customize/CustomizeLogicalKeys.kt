package tv.own.owntv.features.customize

import tv.own.owntv.core.customize.CustomizeKeys
import tv.own.owntv.core.customize.SectionCustomizations
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.features.live.customizationKeys
import tv.own.owntv.features.live.identityKey

/** The full-split customization key for a logical channel row: `ch:<identityKey>`. */
fun logicalCustomizeKey(row: LiveChannelRow): String = CustomizeKeys.logicalChannelKey(row.identityKey)

/** Rename for a logical row: logical `ch:` first, then source variant/legacy fallbacks, else its DB name. */
fun SectionCustomizations.logicalDisplayName(row: LiveChannelRow): String =
    row.customizationKeys().firstNotNullOfOrNull { itemNames[it] } ?: row.channel.name

/** Hidden state for a logical row, considering the logical key and its source variant/legacy keys. */
fun SectionCustomizations.logicalHidden(row: LiveChannelRow): Boolean =
    row.customizationKeys().any { it in hiddenItems }
