package tv.own.owntv.features.settings

import tv.own.owntv.core.launcher.LauncherDeepLink
import tv.own.owntv.core.launcher.LauncherIntegrationRepository
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.settings.StartupChannelRef
import tv.own.owntv.features.live.primarySource

/**
 * Builds the persisted startup reference for a logical Live row. Core's [StartupChannelRef] carries
 * the full-split logical fields (channelId / identityKey) plus the legacy source fields for old builds;
 * itemId stays -1 (the legacy source-row id it used to hold) so a logical id is never overloaded onto
 * it. Source-less logical rows are valid: sourceId is 0 when no playlist source is available.
 */
fun LiveChannelRow.toStartupChannelRef(): StartupChannelRef? {
    val source = primarySource
    val sourceId = source?.sourceId
        ?: channel.primarySourceId
        ?: sources.firstOrNull { it.sourceId > 0L }?.sourceId
        ?: 0L
    val channelId = channel.channelId.takeIf { it > 0L }
    val identityKey = channel.identityKey.takeIf { it.isNotBlank() }
    if (channelId == null && identityKey == null) return null
    return StartupChannelRef(
        sourceId = sourceId.takeIf { it > 0L } ?: 0L,
        remoteId = source?.remoteId,
        name = channel.name,
        itemId = -1L,
        channelId = channelId,
        identityKey = identityKey,
    )
}

/** Whether this persisted startup reference carries full-split logical identity. */
internal fun StartupChannelRef.hasLogicalIdentity(): Boolean =
    channelId?.let { it > 0L } == true || !identityKey.isNullOrBlank()

/**
 * Whether [this] stored startup reference points at [row]: logical channel id first, then identity
 * key, then the legacy source fields for references written before the full split.
 */
fun StartupChannelRef.matchesStartupRow(row: LiveChannelRow): Boolean {
    val logicalId = channelId
    if (logicalId != null && logicalId > 0L) return logicalId == row.channel.channelId
    if (!identityKey.isNullOrBlank()) return identityKey == row.channel.identityKey
    val source = row.primarySource
    val sid = source?.sourceId ?: row.channel.primarySourceId
    if (sourceId > 0L && sid != null && sid != sourceId) return false
    if (!remoteId.isNullOrBlank() && source?.remoteId == remoteId) return true
    return name.isNotBlank() && (name == row.channel.name || name == source?.name)
}

/**
 * Core launcher link for this startup reference: identityKey first (with the logical id as itemId
 * fallback), then logical channelId, then playlist source + remote/name for legacy references, then
 * an old source-row itemId. Core's [LauncherIntegrationRepository.resolveLiveLogical] owns all
 * lookup, visibility, kids and sealed-category checks.
 */
internal fun StartupChannelRef.toLogicalDeepLink(): LauncherDeepLink.Live? {
    val key = identityKey?.takeIf { it.isNotBlank() }
    val logicalId = channelId?.takeIf { it > 0L }
    if (key != null) return LauncherDeepLink.Live(identityKey = key, itemId = logicalId)
    if (logicalId != null) return LauncherDeepLink.Live(itemId = logicalId)
    if (sourceId > 0L && (!remoteId.isNullOrBlank() || name.isNotBlank())) {
        return LauncherDeepLink.Live(
            sourceId = sourceId,
            remoteId = remoteId?.takeIf { it.isNotBlank() },
            name = name.takeIf { it.isNotBlank() },
        )
    }
    if (itemId > 0L) return LauncherDeepLink.Live(itemId = itemId)
    return null
}

/**
 * Resolve a persisted startup reference through Core's logical live launcher path. Null means the
 * channel is missing, hidden, sealed or outside the active profile's playlists.
 */
internal suspend fun resolveStartupLogicalLive(
    profileId: Long,
    ref: StartupChannelRef,
    launcherIntegrationRepository: LauncherIntegrationRepository,
): Long? {
    val link = ref.toLogicalDeepLink() ?: return null
    return launcherIntegrationRepository.resolveLiveLogical(profileId, link)?.channelId
}
