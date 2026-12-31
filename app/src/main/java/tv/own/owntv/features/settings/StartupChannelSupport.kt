package tv.own.owntv.features.settings

import tv.own.owntv.core.customize.CustomizationStore
import tv.own.owntv.core.database.dao.LogicalChannelDao
import tv.own.owntv.core.launcher.LauncherDeepLink
import tv.own.owntv.core.launcher.LauncherLaunchResolver
import tv.own.owntv.core.live.LogicalChannelRepository
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.repository.ActiveProfileSources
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
 * Core launcher link for this startup reference. Logical identity uses the logical id directly (the
 * identity key is resolved by the caller through LogicalChannelDao); legacy references fall back to
 * playlist + remote/name. Null when a logical identity is present but unresolved, or for an old
 * reference carrying only a source-row itemId (the caller's legacy LauncherLaunch fallback owns it).
 */
internal fun StartupChannelRef.toLogicalDeepLink(identityChannelId: Long? = null): LauncherDeepLink.Live? {
    if (hasLogicalIdentity()) {
        val logicalId = channelId?.takeIf { it > 0L } ?: identityChannelId?.takeIf { it > 0L } ?: return null
        return LauncherDeepLink.Live(itemId = logicalId)
    }
    if (sourceId > 0L && (!remoteId.isNullOrBlank() || name.isNotBlank())) {
        return LauncherDeepLink.Live(
            sourceId = sourceId,
            remoteId = remoteId?.takeIf { it.isNotBlank() },
            name = name.takeIf { it.isNotBlank() },
        )
    }
    return null
}

/** Legacy LauncherLaunch lookup order for old startup refs without full-split logical fields. */
internal fun StartupChannelRef.legacyDeepLinks(): List<LauncherDeepLink.Live> = buildList {
    if (sourceId > 0L) {
        if (!remoteId.isNullOrBlank()) add(LauncherDeepLink.Live(sourceId = sourceId, remoteId = remoteId))
        if (name.isNotBlank()) add(LauncherDeepLink.Live(sourceId = sourceId, name = name))
        if (itemId > 0L) add(LauncherDeepLink.Live(sourceId = sourceId, itemId = itemId))
    } else if (itemId > 0L) {
        add(LauncherDeepLink.Live(itemId = itemId))
    }
}

/** Result of aiming a launcher link at the full-split logical Live read model. */
internal sealed interface StartupLiveResolution {
    data class Playable(val channelId: Long) : StartupLiveResolution
    /** The logical channel exists but is hidden/sealed for this profile, so nothing may play. */
    data object Blocked : StartupLiveResolution
    /** No logical channel matched; only old links without logical fields may try the legacy fallback. */
    data object Unresolved : StartupLiveResolution
}

/** Core's [LauncherLaunchResolver.resolveLiveLogical] plus the App's profile visibility check. */
internal suspend fun resolveLogicalLiveLink(
    profileId: Long,
    deepLink: LauncherDeepLink.Live,
    launcherResolver: LauncherLaunchResolver,
    logicalChannels: LogicalChannelRepository,
    customize: CustomizationStore,
    active: ActiveProfileSources,
): StartupLiveResolution {
    val ref = launcherResolver.resolveLiveLogical(profileId, deepLink)
        ?: return if (deepLink.itemId?.let { it > 0L } == true) StartupLiveResolution.Blocked else StartupLiveResolution.Unresolved
    val row = logicalChannels.channelRow(profileId, ref.channelId) ?: return StartupLiveResolution.Blocked
    if (!logicalChannels.isVisible(profileId, active, ref.channelId)) return StartupLiveResolution.Blocked
    if (row.categories.any { customize.sealsCategory(profileId, it) }) return StartupLiveResolution.Blocked
    return StartupLiveResolution.Playable(ref.channelId)
}

/** Resolve a persisted startup reference through Core's logical link path first. */
internal suspend fun resolveStartupLogicalLive(
    profileId: Long,
    ref: StartupChannelRef,
    launcherResolver: LauncherLaunchResolver,
    logicalChannelDao: LogicalChannelDao,
    logicalChannels: LogicalChannelRepository,
    customize: CustomizationStore,
    active: ActiveProfileSources,
): StartupLiveResolution {
    val identityId = ref.identityKey?.takeIf { it.isNotBlank() }
        ?.let { logicalChannelDao.findByIdentityKey(it)?.id }
    val deepLink = ref.toLogicalDeepLink(identityId)
    if (deepLink == null) {
        return if (ref.hasLogicalIdentity()) StartupLiveResolution.Blocked else StartupLiveResolution.Unresolved
    }
    val result = resolveLogicalLiveLink(profileId, deepLink, launcherResolver, logicalChannels, customize, active)
    if (result is StartupLiveResolution.Unresolved && ref.hasLogicalIdentity()) return StartupLiveResolution.Blocked
    return result
}

/**
 * Re-check a legacy-resolved source row against the logical profile visibility and sealed categories,
 * so an old link can never bypass a lock the logical path already enforces.
 */
internal suspend fun validateLegacyLiveLaunch(
    profileId: Long,
    logicalChannelId: Long?,
    fallbackChannelId: Long,
    logicalChannels: LogicalChannelRepository,
    customize: CustomizationStore,
    active: ActiveProfileSources,
): StartupLiveResolution {
    if (logicalChannelId == null) return StartupLiveResolution.Playable(fallbackChannelId)
    val row = logicalChannels.channelRow(profileId, logicalChannelId) ?: return StartupLiveResolution.Blocked
    if (!logicalChannels.isVisible(profileId, active, logicalChannelId)) return StartupLiveResolution.Blocked
    if (row.categories.any { customize.sealsCategory(profileId, it) }) return StartupLiveResolution.Blocked
    return StartupLiveResolution.Playable(logicalChannelId)
}
