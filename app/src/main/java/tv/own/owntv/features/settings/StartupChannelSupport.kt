package tv.own.owntv.features.settings

import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.settings.StartupChannelRef
import tv.own.owntv.features.live.primarySource

/**
 * Builds the persisted startup reference for a logical Live row. Core's [StartupChannelRef] still
 * carries the legacy source fields (sourceId / remoteId / name) plus itemId; we keep those valid and
 * put the logical channel id in itemId so the shell can resolve the logical row first and old refs
 * still fall back through the source row. Null when the row has no positive playlist source id
 * (an invalid reference Core's parser would discard).
 */
fun LiveChannelRow.toStartupChannelRef(): StartupChannelRef? {
    val source = primarySource
    val sourceId = source?.sourceId
        ?: channel.primarySourceId
        ?: sources.firstOrNull { it.sourceId > 0L }?.sourceId
        ?: return null
    if (sourceId <= 0L) return null
    return StartupChannelRef(
        sourceId = sourceId,
        remoteId = source?.remoteId,
        name = channel.name,
        itemId = channel.channelId,
    )
}

/** Whether [this] stored startup reference points at [row] (logical id first, legacy fields fallback). */
fun StartupChannelRef.matchesStartupRow(row: LiveChannelRow): Boolean {
    if (itemId > 0L && itemId == row.channel.channelId) return true
    val source = row.primarySource
    val sid = source?.sourceId ?: row.channel.primarySourceId
    if (sid != null && sid != sourceId) return false
    if (!remoteId.isNullOrBlank() && source?.remoteId == remoteId) return true
    return name == row.channel.name || name == source?.name
}
