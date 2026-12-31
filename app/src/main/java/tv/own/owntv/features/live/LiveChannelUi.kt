package tv.own.owntv.features.live

import tv.own.owntv.core.database.entity.ChannelSourceEntity
import tv.own.owntv.core.database.entity.LogicalChannelEntity
import tv.own.owntv.core.epg.EpgLogoStore
import tv.own.owntv.core.live.ProviderTags
import tv.own.owntv.core.live.toChannelSourceEntity
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.model.ResolvedLiveSource

/**
 * App-side view helpers for the full-split logical channel read model.
 *
 * The UI, Live list, zap list, favorites, history and tune requests use [LiveChannelRow] (one row per
 * logical channel) and its `channel.channelId` as the only identity. Player-core's tune controller and
 * the not-yet-migrated Guide/recordings helpers still accept source-row `ChannelSourceEntity` shapes;
 * the adapters at the bottom of this file are the single boundary where a logical row is narrowed to
 * its chosen source for those legacy seams.
 */

/** Logical channel id, the identity every Live action and tune request uses. */
val LiveChannelRow.id: Long get() = channel.channelId
val LiveChannelRow.identityKey: String get() = channel.identityKey
val LiveChannelRow.name: String get() = channel.name
val LiveChannelRow.number: Int? get() = channel.number
val LiveChannelRow.logoUrl: String? get() = channel.logoUrl

/** Stable logical customization key (`ch:<identityKey>`), the full-split key scheme. */
val LiveChannelRow.logicalKey: String get() = "ch:${channel.identityKey}"

/** True when any active source of the logical channel advertises an archive. */
val LiveChannelRow.catchup: Boolean get() = catchUpAvailable || channel.catchup

/** Widest archive across the logical channel's active sources. */
val LiveChannelRow.catchupDays: Int get() = maxOf(catchUpDays, channel.catchupDays)

/** The source a row currently prefers (pin > preferred > primary > remembered > first enabled). */
val LiveChannelRow.primarySource: LiveSource?
    get() = selectedPreviewSource
        ?: sources.firstOrNull { it.enabled }
        ?: sources.firstOrNull()

/** Playlist/provider source id of the row's selected source. */
val LiveChannelRow.sourceId: Long? get() = primarySource?.sourceId

/** The provider folder the row is shown under when it needs one category. */
val LiveChannelRow.primaryCategoryId: Long?
    get() = primarySource?.categoryId
        ?: sources.firstNotNullOfOrNull { it.categoryId }
        ?: categories.firstOrNull()

/** Logo for display: the active guide feed's icon for the resolved EPG binding, else the channel's logo. */
val LiveChannelRow.displayLogoUrl: String?
    get() {
        val key = epgChannelId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val epgIcon = key?.let { EpgLogoStore.icons[it] }
        return epgIcon ?: channel.logoUrl ?: primarySource?.logoUrl
    }

/** True when any of the logical row's categories is currently sealed by a category lock. */
fun LiveChannelRow.hasSealedCategory(sealedCategoryIds: Set<Long>): Boolean =
    categories.any { it in sealedCategoryIds }

/** True when the row belongs to categories and every one of them is unreachable (hidden, not linked). */
fun LiveChannelRow.allCategoriesUnreachable(unreachableCategoryIds: Set<Long>): Boolean =
    categories.isNotEmpty() && categories.all { it in unreachableCategoryIds }

/** Every customization key this logical row answers to: logical `ch:` first, then source variant/legacy keys. */
fun LiveChannelRow.customizationKeys(): List<String> = buildList {
    add(logicalKey)
    sources.forEach { addAll(it.customizationKeys()) }
}

fun LiveSource.customizationKeys(): List<String> = listOf(
    "v:${sourceId}:${remoteId ?: name}",
    "${sourceId}:${remoteId ?: name}",
)

/** Provider quality/format marks parsed from a source's own/provider name. */
val LiveSource.qualityTags: List<String>
    get() = (ProviderTags.parse(name).tags + ProviderTags.parse(providerName.orEmpty()).tags).distinct()

/** Stable label for the Sources dialog: playlist first, then provider, then cleaned channel name. */
val LiveSource.sourceLabel: String
    get() = playlistName?.takeIf { it.isNotBlank() }
        ?: providerName?.takeIf { it.isNotBlank() }
        ?: ProviderTags.parse(name).name.ifBlank { name }

/** Catch-up capability label data for the source row (days, 0 when it has no archive). */
val LiveSource.archiveDays: Int get() = if (catchup) catchupDays else 0

/** A logical channel row plus when it was last watched, for History/recently-watched surfaces. */
data class LiveHistoryRow(val channel: LiveChannelRow, val watchedAt: Long)

/** One source as the Sources dialog lists it. */
data class LiveSourceOption(
    val sourceRowId: Long,
    val label: String,
    val detail: String?,
    val tags: List<String>,
    val catchup: Boolean,
    val catchupDays: Int,
    val pinned: Boolean,
    val remembered: Boolean,
    val playing: Boolean,
    val enabled: Boolean,
)

data class LiveSourcesSnapshot(
    val channelId: Long,
    val channelName: String,
    val sources: List<LiveSourceOption>,
    val pinnedSourceRowId: Long?,
)

/**
 * Narrow a logical row to its chosen source for legacy seams (player-core's source-row tune controller,
 * Guide/Programme pages, recordings until Phase 2b). Keeps the logical id on `channelId` and the logical
 * display metadata on the row so callbacks back to Live resolve the logical channel.
 */
fun LiveChannelRow.toSourceAdapter(source: LiveSource? = primarySource): ChannelSourceEntity {
    val src = source ?: primarySource
    val base = src?.toChannelSourceEntity()
        ?: ChannelSourceEntity(sourceId = 0L, channelId = channel.channelId, name = channel.name, streamUrl = "")
    return base.copy(
        channelId = channel.channelId,
        identityKey = channel.identityKey,
        sourceId = base.sourceId,
        name = channel.name,
        providerName = base.providerName ?: channel.originalName,
        logoUrl = displayLogoUrl,
        epgChannelId = epgChannelId ?: base.epgChannelId,
        number = channel.number,
        categoryId = src?.categoryId ?: primaryCategoryId,
    )
}

/** Legacy-shaped channel carrying the logical channel's widest archive window (guide/timeshift seams). */
fun LiveChannelRow.toLegacyChannelEntity(source: LiveSource? = primarySource): ChannelSourceEntity =
    toSourceAdapter(source).copy(
        catchup = catchup,
        catchupDays = catchupDays,
    )

/**
 * Display-only source shape for the not-yet-migrated More Favorites/History cards: carries the logical
 * id on `id` so taps, counts and `onNow` lookups all key on the same logical channel.
 */
fun LiveChannelRow.toDisplayChannel(): ChannelSourceEntity =
    toLegacyChannelEntity().copy(id = channel.channelId)

/** Player-core adapter for a planned source: keeps the source row id + playlist and logical display identity. */
fun LiveChannelRow.playbackAdapter(
    resolved: ResolvedLiveSource,
    source: LiveSource?,
): ChannelSourceEntity {
    val base = source?.toChannelSourceEntity() ?: ChannelSourceEntity(
        id = resolved.sourceRowId,
        channelId = channel.channelId,
        sourceId = resolved.sourceId,
        name = channel.name,
        streamUrl = resolved.url,
    )
    return base.copy(
        channelId = channel.channelId,
        sourceId = resolved.sourceId,
        name = channel.name,
        providerName = base.providerName ?: channel.originalName,
        logoUrl = displayLogoUrl,
        epgChannelId = epgChannelId ?: base.epgChannelId,
        number = channel.number,
        categoryId = base.categoryId ?: primaryCategoryId,
        streamUrl = base.streamUrl.ifBlank { resolved.url },
        httpHeaders = base.httpHeaders ?: resolved.httpHeaders,
        drmConfig = base.drmConfig ?: resolved.drmConfig,
        manifestType = base.manifestType ?: resolved.manifestType,
        directSource = base.directSource ?: resolved.directSource,
        catchup = base.catchup,
        catchupDays = base.catchupDays,
    )
}

/** Convert a resolved source back to a logical-channel entity for the Core logical guide/archive APIs. */
fun LiveChannelRow.toLogicalEntity(): LogicalChannelEntity = LogicalChannelEntity(
    id = channel.channelId,
    identityKey = channel.identityKey,
    identityBase = "",
    name = channel.name,
    originalName = channel.originalName,
    logoUrl = channel.logoUrl,
    epgChannelId = epgChannelId ?: channel.epgChannelId,
    number = channel.number,
    sortOrder = channel.sortOrder,
    primarySourceId = channel.primarySourceId,
    preferredSourceId = channel.preferredSourceId,
    catchup = catchup,
    catchupDays = catchupDays,
)
