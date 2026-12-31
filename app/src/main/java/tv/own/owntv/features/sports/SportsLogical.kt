package tv.own.owntv.features.sports

import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.live.LogicalChannelRepository
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.sports.WatchOption
import tv.own.owntv.features.live.catchup
import tv.own.owntv.features.live.catchupDays
import tv.own.owntv.features.live.displayLogoUrl
import tv.own.owntv.features.live.id
import tv.own.owntv.features.live.name
import tv.own.owntv.features.live.number
import tv.own.owntv.features.live.primaryCategoryId

/** The logical channel id behind a WatchOption's source-row channel (source rows keep their row id for tuning). */
fun logicalChannelId(channel: ChannelEntity?): Long? = channel?.let { it.channelId ?: it.id }

fun WatchOption.logicalChannelId(): Long? = logicalChannelId(channel)

/** Sports reminder option: the logical channel id is what ReminderManager/Guide store and resolve. */
fun WatchOption.forLogicalReminder(): WatchOption {
    val logicalId = logicalChannelId() ?: return this
    return copy(channel = channel.copy(id = logicalId), facets = facets.copy(name = channel.name))
}

/**
 * Enrich a source-row channel with its logical channel's user-facing fields (renamed name, logical
 * number, logo, resolved EPG binding) while keeping the source row id/playlist/stream binding intact.
 */
fun LiveChannelRow.enrichSportsChannel(channel: ChannelEntity): ChannelEntity = channel.copy(
    channelId = id,
    name = name,
    number = number,
    logoUrl = displayLogoUrl,
    epgChannelId = epgChannelId,
    catchup = catchup,
    catchupDays = catchupDays,
    categoryId = channel.categoryId ?: primaryCategoryId,
)

suspend fun LogicalChannelRepository.enrichSportsChannel(profileId: Long, channel: ChannelEntity): ChannelEntity {
    val logicalId = channel.channelId ?: channel.id
    val row = channelRow(profileId, logicalId) ?: return channel
    return row.enrichSportsChannel(channel)
}

suspend fun LogicalChannelRepository.enrichSportsOptions(profileId: Long, options: List<WatchOption>): List<WatchOption> =
    options.map { option ->
        val enriched = enrichSportsChannel(profileId, option.channel)
        option.copy(channel = enriched, facets = option.facets.copy(name = enriched.name))
    }
