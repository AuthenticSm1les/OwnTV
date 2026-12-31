package tv.own.owntv.features.search

import tv.own.owntv.core.content.SearchReader
import tv.own.owntv.features.live.id

/**
 * Logical search results collapse duplicate channels/movies/series by their logical row id and
 * programmes by (logical channel id, programme id — or guide/start/title when an id is missing).
 */
internal fun SearchReader.LogicalSearchResults.deduped(): SearchReader.LogicalSearchResults = copy(
    channels = channels.distinctBy { it.id },
    programmes = programmes.distinctBy { found ->
        val p = found.programme
        val programmeKey: Any = p.id.takeIf { it > 0 } ?: Triple(p.epgChannelId, p.startMs, p.title)
        found.channel.id to programmeKey
    },
    movies = movies.distinctBy { it.id },
    series = series.distinctBy { it.id },
)
