package com.example.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.VAULT_UNLOCK_DURATIONS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VaultDurationSettingsTest {
    @Test fun everyChoicePersistsAndCanBeReadFromANewRepository() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        val original = settings.vaultUnlockSecondsFlow.first()
        try {
            for (seconds in VAULT_UNLOCK_DURATIONS) {
                settings.setVaultUnlockSeconds(seconds)
                assertEquals(seconds, SettingsRepository(context).vaultUnlockSecondsFlow.first())
            }
        } finally { settings.setVaultUnlockSeconds(original) }
    }
}
