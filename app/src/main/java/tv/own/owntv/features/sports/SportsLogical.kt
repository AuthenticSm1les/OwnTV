package tv.own.owntv.features.sports

import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.sports.GuideSport
import tv.own.owntv.core.sports.LogicalGuideSportItem
import tv.own.owntv.core.sports.LogicalWatchOption

/**
 * The source binding a logical Sports option should tune: the option's [LogicalWatchOption.selectedSource]
 * first (Core's planner selection), then the first eligible source (optionally restricted to [sourceIds]).
 * Core's `eligibleSource()` still returns a disabled `selectedSource`, so this enabled-aware guard stays
 * at the App boundary until Core fixes it.
 */
fun LogicalWatchOption.playbackSource(sourceIds: Set<Long> = emptySet()): LiveSource? {
    fun matches(source: LiveSource) = sourceIds.isEmpty() || source.sourceId in sourceIds
    val selected = selectedSource
    if (selected != null && selected.enabled && matches(selected)) return selected
    return eligibleSources.firstOrNull { matches(it) }
}

/** Concrete source row to request from Live's logical planner for this option. */
fun LogicalWatchOption.playbackSourceRowId(sourceIds: Set<Long> = emptySet()): Long? =
    playbackSource(sourceIds)?.sourceRowId

/** Provider-facing channel name shown in "Sport on your channels now". */
internal fun LogicalWatchOption.sportChannelName(): String = facets.name.ifBlank { channel.name }

/** Channel logo for the row, falling back to the selected source's logo when the logical ref has none. */
internal fun LogicalWatchOption.sportChannelLogoUrl(): String? = channel.logoUrl ?: selectedSource?.logoUrl

/** One card of "Sport on your channels now" resolved to its first channel and all logical options. */
internal data class SportOnChannelsCard(
    val sport: GuideSport,
    val title: String,
    val startMs: Long,
    val stopMs: Long,
    val channel: LogicalWatchOption,
    val channels: List<LogicalWatchOption>,
)

/** Map a logical Core guide row to the card the hub draws; null when it has no channels. */
internal fun LogicalGuideSportItem.onChannelsCard(): SportOnChannelsCard? {
    val first = channels.firstOrNull() ?: return null
    return SportOnChannelsCard(sport, title, startMs, stopMs, first, channels)
}
