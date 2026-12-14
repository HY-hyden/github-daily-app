package com.hongyang.githubdaily.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GitHubDailyDatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        GitHubDailyDatabase::class.java,
    )

    @Test
    fun migrate2To3_addsDetailTextAndValidatesSchema() {
        val databaseName = "migration-2-3"

        helper.createDatabase(databaseName, 2).apply {
            execSQL(
                "INSERT INTO projects " +
                    "(id, fullName, url, stars, language, description, plainSummary, aiOneLiner, category) " +
                    "VALUES ('owner/repo', 'owner/repo', 'https://github.com/owner/repo', 428, " +
                    "'Kotlin', 'desc', 'plain', 'one liner', '效率')",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            3,
            true,
            GitHubDailyDatabase.MIGRATION_2_3,
        )
        try {
            migrated.query(
                "SELECT plainSummary, aiOneLiner, category, detailText " +
                    "FROM projects WHERE id = 'owner/repo'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("plain", cursor.getString(0))
                assertEquals("one liner", cursor.getString(1))
                assertEquals("效率", cursor.getString(2))
                assertTrue(cursor.isNull(3))
            }
        } finally {
            migrated.close()
        }
    }

    @Test
    fun migrate1To2_addsColumnsBackfillsStarsAndValidatesSchema() {
        val databaseName = "migration-1-2"

        helper.createDatabase(databaseName, 1).apply {
            execSQL(
                "INSERT INTO projects (id, fullName, url, stars, language, description) " +
                    "VALUES ('owner/repo', 'owner/repo', 'https://github.com/owner/repo', 428, 'Kotlin', 'desc')",
            )
            execSQL(
                "INSERT INTO snapshot_items (date, projectId, rank) " +
                    "VALUES ('2026-12-13', 'owner/repo', 1)",
            )
            execSQL(
                "INSERT INTO snapshot_items (date, projectId, rank) " +
                    "VALUES ('2026-12-13', 'owner/missing', 2)",
            )
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            databaseName,
            2,
            true,
            GitHubDailyDatabase.MIGRATION_1_2,
        )
        try {
            migrated.query(
                "SELECT plainSummary, aiOneLiner, category FROM projects WHERE id = 'owner/repo'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertTrue(cursor.isNull(0))
                assertTrue(cursor.isNull(1))
                assertTrue(cursor.isNull(2))
            }

            migrated.query(
                "SELECT stars FROM snapshot_items WHERE date = '2026-12-13' AND projectId = 'owner/repo'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(428L, cursor.getLong(0))
            }
            migrated.query(
                "SELECT stars FROM snapshot_items WHERE date = '2026-12-13' AND projectId = 'owner/missing'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0L, cursor.getLong(0))
            }

            // The entity annotation and migration must agree on the column default.
            migrated.execSQL(
                "INSERT INTO snapshot_items (date, projectId, rank) " +
                    "VALUES ('2026-12-14', 'owner/repo', 2)",
            )
            migrated.query(
                "SELECT stars FROM snapshot_items WHERE date = '2026-12-14'",
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0L, cursor.getLong(0))
            }
        } finally {
            migrated.close()
        }
    }
}
