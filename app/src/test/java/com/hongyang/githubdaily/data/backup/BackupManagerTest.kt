package com.hongyang.githubdaily.data.backup

import com.hongyang.githubdaily.data.local.entity.FavoriteEntity
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BackupManagerTest {

    @Test
    fun zipBackupRoundTripsFavoritesNotesAndSettings() = runTest {
        val source = FakeBackupDataSource(
            payload = BackupPayload(
                favorites = listOf(FavoriteEntity("owner/repo", 123L)),
                notes = listOf(NoteEntity("owner/repo", "我的感想", "效率,待尝试", 456L)),
                settings = BackupSettings(
                    themeMode = "DARK",
                    focusKeywords = "Android,效率",
                    lastSuccessfulSync = 789L,
                ),
            ),
        )
        val bytes = BackupManager(source).export()

        val target = FakeBackupDataSource()
        BackupManager(target).import(bytes)

        assertNotNull(target.payload)
        assertEquals(1, target.payload.favorites.size)
        assertEquals("owner/repo", target.payload.favorites.single().fullName)
        assertEquals("我的感想", target.payload.notes.single().text)
        assertEquals("DARK", target.payload.settings.themeMode)
        assertEquals("Android,效率", target.payload.settings.focusKeywords)
    }

    @Test(expected = IllegalArgumentException::class)
    fun malformedArchiveIsRejected() = runTest {
        BackupManager(FakeBackupDataSource()).import("not a zip".encodeToByteArray())
    }

    private class FakeBackupDataSource(
        var payload: BackupPayload = BackupPayload(
            favorites = emptyList(),
            notes = emptyList(),
            settings = BackupSettings("SYSTEM", "", null),
        ),
    ) : BackupDataSource {
        override suspend fun load(): BackupPayload = payload

        override suspend fun restore(payload: BackupPayload) {
            this.payload = payload
        }
    }
}