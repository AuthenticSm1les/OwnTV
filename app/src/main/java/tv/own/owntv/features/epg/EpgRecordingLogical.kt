package tv.own.owntv.features.epg

import tv.own.owntv.core.database.entity.EpgProgrammeEntity
import tv.own.owntv.core.database.entity.LogicalChannelEntity
import tv.own.owntv.core.database.entity.RecordingEntity
import tv.own.owntv.core.model.LiveSource

/** A scheduled guide recording bound to the logical channel and its chosen source row. */
internal fun logicalProgrammeRecording(
    profileId: Long,
    channel: LogicalChannelEntity,
    source: LiveSource,
    programme: EpgProgrammeEntity,
    startMs: Long,
    stopMs: Long,
): RecordingEntity = RecordingEntity(
    profileId = profileId,
    sourceId = source.sourceId,
    channelId = channel.id,
    channelSourceId = source.sourceRowId,
    channelName = channel.name,
    channelIconUrl = source.logoUrl ?: channel.logoUrl,
    epgChannelId = source.epgChannelId ?: channel.epgChannelId,
    streamUrl = source.streamUrl,
    httpHeaders = source.httpHeaders,
    title = programme.title,
    description = programme.description,
    programmeStartMs = programme.startMs,
    programmeStopMs = programme.stopMs,
    startMs = startMs,
    stopMs = stopMs,
)
