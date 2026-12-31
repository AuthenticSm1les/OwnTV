package tv.own.owntv.features.sports

import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.sports.LogicalWatchOption
import tv.own.owntv.core.sports.WatchOption

/**
 * The source binding a logical Sports option should tune: the option's [LogicalWatchOption.selectedSource]
 * first (Core's planner selection), then the first eligible source (optionally restricted to [sourceIds]).
 */
fun LogicalWatchOption.playbackSource(sourceIds: Set<Long> = emptySet()): LiveSource? {
    val selected = selectedSource
    if (selected != null && selected.enabled && (sourceIds.isEmpty() || selected.sourceId in sourceIds)) return selected
    return eligibleSource(sourceIds)
}

/** Concrete source row to request from Live's logical planner for this option. */
fun LogicalWatchOption.playbackSourceRowId(sourceIds: Set<Long> = emptySet()): Long? =
    playbackSource(sourceIds)?.sourceRowId

/**
 * Minimal boundary adapter for Core's [tv.own.owntv.core.sports.SportsAlertsSetup], which still takes
 * legacy [WatchOption]s: the reminder stores the logical channel id, its selected source's guide binding
 * and the provider-facing channel name. Core should add a LogicalWatchOption overload and remove this.
 */
fun LogicalWatchOption.toReminderWatchOption(): WatchOption {
    val source = selectedSource ?: eligibleSource()
    val name = facets.name.ifBlank { source?.providerName ?: source?.name ?: channel.name }
    return WatchOption(
        channel = ChannelEntity(
            id = channel.channelId,
            channelId = channel.channelId,
            sourceId = source?.sourceId ?: 0L,
            name = name,
            epgChannelId = selectedSource?.epgChannelId ?: channel.epgChannelId,
            number = channel.number,
            logoUrl = channel.logoUrl,
            streamUrl = source?.streamUrl.orEmpty(),
        ),
        tier = tier,
        guideTitle = guideTitle,
        facets = facets.copy(name = name),
    )
}
