package tv.own.owntv.features.categorylock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import org.koin.compose.koinInject
import tv.own.owntv.core.categorylock.sealedCategoryIds
import tv.own.owntv.core.customize.CustomizationStore
import tv.own.owntv.core.database.dao.LogicalChannelDao
import tv.own.owntv.core.database.entity.ReminderEntity
import tv.own.owntv.core.model.MediaType
import tv.own.owntv.core.reminder.ReminderManager

/**
 * The programme reminder to bring up now for [profileId], null when none is due. One on a channel
 * filed under a locked category waits: it neither asks nor switches until the PIN opens the
 * category, so a reminder cannot show or tune what the lock keeps out of sight.
 */
@Composable
internal fun rememberDueReminder(profileId: Long?): ReminderEntity? {
    val reminders = koinInject<ReminderManager>()
    val customize = koinInject<CustomizationStore>()
    val channels = koinInject<LogicalChannelDao>()
    val due = remember(profileId, reminders, customize, channels) {
        if (profileId == null) flowOf(null)
        else combine(reminders.due, customize.sealedCategoryIds(profileId, MediaType.LIVE)) { all, sealed ->
            all.firstOrNull { reminder ->
                reminder.profileId == profileId &&
                    (sealed.isEmpty() || channels.categoryIds(reminder.channelId).none { it in sealed })
            }
        }
    }
    val reminder by due.collectAsStateWithLifecycle(null)
    return reminder
}
