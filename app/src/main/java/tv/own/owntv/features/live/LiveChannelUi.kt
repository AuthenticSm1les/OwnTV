package tv.own.owntv.features.live

import tv.own.owntv.core.epg.EpgLogoStore
import tv.own.owntv.core.live.LogicalTimeshiftTarget
import tv.own.owntv.core.live.ProviderTags
import tv.own.owntv.core.model.LiveChannelRef
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.core.model.LiveSource
import tv.own.owntv.core.model.TunePlan

/**
 * App-side view helpers for the full-split logical channel read model.
 *
 * The UI, Live list, zap list, favorites, history, Home live heroes and tune requests use
 * [LiveChannelRow] (one row per logical channel) and its `channel.channelId` as the only identity.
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

/** True when the logical channel has a real source choice (more than one enabled source). */
val LiveChannelRow.hasSourceChoice: Boolean
    get() = if (sources.isNotEmpty()) sources.count { it.enabled } > 1 else channel.sourceCount > 1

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

/** Source row id a logical preview/tune plan opens first (the chosen candidate, else the first candidate). */
internal fun previewSourceRowId(plan: TunePlan): Long? =
    plan.chosen?.sourceRowId ?: plan.candidates.firstOrNull()?.sourceRowId

/**
 * Logo for display: the active guide feed's icon for the resolved logical EPG binding, else the
 * channel's logo, else the selected source's logo.
 */
val LiveChannelRow.displayLogoUrl: String?
    get() = EpgLogoStore.iconFor(this) ?: channel.logoUrl ?: primarySource?.logoUrl

/**
 * Logical ref for Core's LiveTimeshift overloads carrying the row's aggregate archive capability.
 * Passing no source preserves the row-wide catch-up window across active sources.
 */
internal fun LiveChannelRow.timeshiftRef(): LiveChannelRef =
    channel.copy(catchup = catchup, catchupDays = catchupDays)

/** Logical channel id of a Core timeshift target (logical entity or ref). */
internal fun LogicalTimeshiftTarget.channelId(): Long = when (this) {
    is LogicalTimeshiftTarget.Entity -> channel.id
    is LogicalTimeshiftTarget.Ref -> channel.channelId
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
) {
    /** Only the currently playing source row carries the selected radio; a pin is a separate marker. */
    val selected: Boolean get() = playing
}

data class LiveSourcesSnapshot(
    val channelId: Long,
    val channelName: String,
    val sources: List<LiveSourceOption>,
    val pinnedSourceRowId: Long?,
) {
    /** True when the channel offers a real choice (more than one enabled source). */
    val hasChoice: Boolean get() = sources.count { it.enabled } > 1

    /** The Sources entry/dialog is only offered when there is a source to choose. */
    val sourcesAvailable: Boolean get() = hasChoice

    /** Auto is a clear-pin action and only belongs beside a real multi-source choice. */
    val showAutoRow: Boolean get() = hasChoice

    /** Pinning only makes sense when there is more than one source to prefer. */
    val canPinSource: Boolean get() = hasChoice

    /** The only row allowed to show the selected radio: the currently playing source. */
    val selectedSourceRowId: Long? get() = sources.firstOrNull { it.selected }?.sourceRowId
}
