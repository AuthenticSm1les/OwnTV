package tv.own.owntv.features.home

import tv.own.owntv.core.database.entity.ChannelEntity
import tv.own.owntv.core.home.HeroItem
import tv.own.owntv.core.model.LiveChannelRow
import tv.own.owntv.features.live.toDisplayChannel

/** Logical channel id of a Home hero/live item (source rows project their logical owner). */
internal fun homeLogicalChannelId(channel: ChannelEntity): Long = channel.channelId ?: channel.id

/** Rebind a live hero to its logical row's display adapter (logical id, name, number, logo, archive). */
internal fun bindLogicalHero(item: HeroItem, row: LiveChannelRow?): HeroItem =
    if (item is HeroItem.LiveHero && row != null) item.copy(channel = row.toDisplayChannel()) else item
