package tv.own.owntv.features.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.R
import tv.own.owntv.core.sync.local.SyncFailure

class LocalSyncFailureTextTest {

    @Test
    fun `backup too new from another device uses the shared backup string`() {
        assertEquals(R.string.settings_backup_too_new, SyncFailure.BackupTooNew.messageRes())
    }

    @Test
    fun `other local sync failures keep their own messages`() {
        assertEquals(R.string.local_sync_error_unreachable, SyncFailure.Unreachable.messageRes())
        assertEquals(R.string.local_sync_error_unauthorized, SyncFailure.NotAuthorized.messageRes())
        assertEquals(R.string.local_sync_error_bad_payload, SyncFailure.BadPayload.messageRes())
        assertEquals(R.string.local_sync_error_unknown, SyncFailure.Unknown.messageRes())
    }
}
