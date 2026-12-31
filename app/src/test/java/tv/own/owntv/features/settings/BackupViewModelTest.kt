package tv.own.owntv.features.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import tv.own.owntv.core.backup.BackupManager

class BackupViewModelTest {

    @Test
    fun `backup too new maps to typed state with file and supported versions`() {
        val error = BackupManager.BackupTooNewException(fileVersion = 40, supportedVersion = 32)
        assertEquals(
            BackupViewModel.State.TooNew(fileVersion = 40, supportedVersion = 32),
            backupFailureState(error, BackupError.READ),
        )
        assertEquals(
            BackupViewModel.State.TooNew(fileVersion = 40, supportedVersion = 32),
            backupFailureState(error, BackupError.IMPORT),
        )
    }

    @Test
    fun `other backup failures keep their operation error`() {
        assertEquals(
            BackupViewModel.State.Error(BackupError.READ),
            backupFailureState(IllegalStateException("bad json"), BackupError.READ),
        )
        assertEquals(
            BackupViewModel.State.Error(BackupError.IMPORT),
            backupFailureState(IllegalStateException("bad restore"), BackupError.IMPORT),
        )
    }
}
