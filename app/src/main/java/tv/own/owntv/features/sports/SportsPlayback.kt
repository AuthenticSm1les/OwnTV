package tv.own.owntv.features.sports

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.database.dao.SourceDao
import tv.own.owntv.core.repository.activeProfileSources
import tv.own.owntv.core.settings.SettingsRepository
import tv.own.owntv.core.sports.AlertKind
import tv.own.owntv.core.sports.AlertSnapshot
import tv.own.owntv.core.sports.Demand
import tv.own.owntv.core.sports.MatchAlert
import tv.own.owntv.core.sports.MatchAlertDiff
import tv.own.owntv.core.sports.SportsMemory
import tv.own.owntv.core.sports.SportsRepository
import tv.own.owntv.core.sports.WatchFilter
import tv.own.owntv.core.sports.WatchList
import tv.own.owntv.core.sports.WatchOption
import tv.own.owntv.core.sports.WatchReader
import tv.own.owntv.core.sports.model.Match
import tv.own.owntv.core.sports.online.OnlineEvent
import tv.own.owntv.core.sports.online.OnlineEventRepository
import tv.own.owntv.core.sports.online.OnlineResolveResult
import tv.own.owntv.core.sports.online.ResolvedOnlineStream
import java.util.Locale

/** A channel started from a match: the match, and every channel showing it, best first (after the filter). */
data class SportsSession(val match: Match, val options: List<WatchOption>)

/** An online event stream playing (or last tried) from a match page. */
data class OnlineSession(val event: OnlineEvent, val stream: ResolvedOnlineStream)

/**
 * What the player knows about Sports: which match the playing channel was started from, its
 * score while the info bar is open, and goals in *other* followed matches for the toast. Nothing here
 * touches playback; with no session, or ESPN unreachable, the player is exactly the plain Live player.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SportsPlayback(
    private val settings: SettingsRepository,
    private val sourceDao: SourceDao,
    private val repository: SportsRepository,
    private val watchReader: WatchReader,
    private val onlineRepository: OnlineEventRepository,
) {
    private val _session = MutableStateFlow<SportsSession?>(null)
    val session: StateFlow<SportsSession?> = _session.asStateFlow()

    private val _onlineSession = MutableStateFlow<OnlineSession?>(null)
    val onlineSession: StateFlow<OnlineSession?> = _onlineSession.asStateFlow()

    fun startOnline(event: OnlineEvent, stream: ResolvedOnlineStream) {
        _onlineSession.value = OnlineSession(event, stream)
    }

    /** Online events merged with the current ESPN board for [match], using the profile's providers. */
    suspend fun onlineFor(match: Match): List<OnlineEvent> {
        val c = settings.activeSportsConfig.first()
        if (c.onlineEventProviders.none { it.enabled }) return emptyList()
        return onlineRepository.board(c.onlineEventProviders, repository.board.value.matches).forMatch(match.key)
    }

    suspend fun onlineEventsForCurrent(): List<OnlineEvent> {
        _onlineSession.value?.let { return listOf(it.event) }
        val m = _session.value?.match ?: return emptyList()
        return onlineFor(m)
    }

    suspend fun resolveOnline(event: OnlineEvent, sourceId: String? = null): OnlineResolveResult {
        val c = settings.activeSportsConfig.first()
        return onlineRepository.resolve(event, sourceId, c.onlineEventProviders)
    }

    /** The match page the player's *Match* button asked for, and the channel Back from it returns to. */
    val pendingMatch = MutableStateFlow<Pair<Match, ChannelEntity?>?>(null)

    /** The team page Settings → Sports → My teams asked for: the section opens on it. */
    val pendingTeam = MutableStateFlow<tv.own.owntv.core.sports.FollowedTeam?>(null)

    /** The chosen sport and league chips: kept while the app runs, back to All on a fresh start. */
    internal var hubChip: Set<HubChip> = emptySet()
    var hubLeague: Set<String> = emptySet()

    /** The match page a channel was played full screen from: Back from the player lands on it again. */
    var returnToMatch: Match? = null

    /** The channel last played from a match page, so its row takes focus again on return. */
    var lastPlayedChannelId: Long? = null

    fun start(match: Match, options: List<WatchOption>) { _session.value = SportsSession(match, options) }

    /** [match] as it stands now, refreshed while collected (`Demand.PlayerScore`: that one league, 30 s live). */
    fun score(match: Match): Flow<Match> =
        repository.observe(Demand.PlayerScore(match)).map { it.match(match.key) ?: match }.distinctUntilChanged()

    /**
     * Goals in other followed matches, while collected and only with Goal alerts on. The followed leagues
     * are watched as the Home row watches them (live ones every 60 s). A match's first sighting only
     * records it, so opening the player never replays goals scored before.
     */
    fun goals(): Flow<MatchAlert> = settings.activeSportsConfig.map { it.alerts.enabled }.distinctUntilChanged().flatMapLatest { on ->
        if (!on) emptyFlow() else flow {
            val seen = HashMap<String, AlertSnapshot>()
            repository.observe(Demand.HomeRow).collect { board ->
                val config = settings.activeSportsConfig.first()
                val followed = config.leagues.toSet()
                for (m in board.today.values.flatten()) {
                    if (!MatchAlertDiff.wants(config, followed, m)) continue
                    val before = seen.put(m.key, AlertSnapshot.of(m)) ?: continue
                    if (m.key == _session.value?.match?.key) continue
                    MatchAlertDiff.diff(before, m, setOf(AlertKind.GOALS))
                        .filter { it.kind == MatchAlert.Kind.GOAL }
                        .forEach { emit(it) }
                }
            }
        }
    }

    /**
     * [match]'s channels as "Watch live" lists them by default (the profile's filter) — only if Find
     * channels already found them; empty otherwise, and nothing is searched here.
     */
    suspend fun channelsFor(match: Match): List<WatchOption> {
        val config = settings.activeSportsConfig.first()
        val options = watchReader.found(match) { SportsMemory.rememberedFor(config, it) } ?: return emptyList()
        val liveSources = activeProfileSources(settings, sourceDao).first().liveSourceIds
        return WatchList.of(options, WatchFilter.from(config, Locale.getDefault().language, liveSources)).shown
    }
}
