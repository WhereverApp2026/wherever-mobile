package com.wherever.mobile.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Migraciones de Room contra los esquemas exportados en `app/schemas` (sin borrar la caché). */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        WhereverDatabase::class.java
    )

    @Test
    fun migration1To2KeepsProfileWithoutSensitiveConsent() {
        helper.createDatabase(DB_NAME, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO user_profile (id, name, email, emailVerified, mode, points, level, weekStreak, version,
                    tastes_categories, tastes_budgetMin, tastes_budgetMax, tastes_restrictions, tastes_allergies,
                    pref_mobility, pref_theme, pref_units, pref_notifReservations, pref_notifCoupons,
                    pref_notifGroups, pref_notifReviews, pref_notifPromotions,
                    priv_location, priv_personalizedLearning, priv_mood, priv_usageData, priv_searchableByPhone)
                VALUES ('u1', 'Ana', 'ana@ejemplo.com', 1, 'explorar', 50, 'Explorador', 0, 3,
                    'cafes', 100, 500, '', '', 'a_pie', 'sistema', 'km', 1, 1, 1, 1, 0, 1, 1, 0, 1, 0)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 2, true, MIGRATION_1_2).use { db ->
            db.query("SELECT name, version, priv_sensitiveData FROM user_profile WHERE id = 'u1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Ana", cursor.getString(0))
                assertEquals(3L, cursor.getLong(1))
                assertEquals(0, cursor.getInt(2))
            }
        }
    }

    @Test
    fun migration2To3KeepsProfileWithoutPhoto() {
        helper.createDatabase(DB_NAME, 2).use { db ->
            db.execSQL(
                """
                INSERT INTO user_profile (id, name, email, emailVerified, mode, points, level, weekStreak, version,
                    tastes_categories, tastes_budgetMin, tastes_budgetMax, tastes_restrictions, tastes_allergies,
                    pref_mobility, pref_theme, pref_units, pref_notifReservations, pref_notifCoupons,
                    pref_notifGroups, pref_notifReviews, pref_notifPromotions,
                    priv_location, priv_personalizedLearning, priv_mood, priv_usageData, priv_searchableByPhone,
                    priv_sensitiveData)
                VALUES ('u1', 'Ana', 'ana@ejemplo.com', 1, 'explorar', 50, 'Explorador', 0, 4,
                    'cafes', 100, 500, '', '', 'a_pie', 'sistema', 'km', 1, 1, 1, 1, 0, 1, 1, 0, 1, 0, 1)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 3, true, MIGRATION_2_3).use { db ->
            db.query(
                "SELECT name, version, priv_sensitiveData, photoUrl FROM user_profile WHERE id = 'u1'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Ana", cursor.getString(0))
                assertEquals(4L, cursor.getLong(1))
                assertEquals(1, cursor.getInt(2))
                assertTrue(cursor.isNull(3))
            }
        }
    }

    @Test
    fun migration3To4AddsUsernameAndKeepsSearchable() {
        helper.createDatabase(DB_NAME, 3).use { db ->
            db.execSQL(
                """
                INSERT INTO user_profile (id, name, email, emailVerified, mode, points, level, weekStreak, version,
                    tastes_categories, tastes_budgetMin, tastes_budgetMax, tastes_restrictions, tastes_allergies,
                    pref_mobility, pref_theme, pref_units, pref_notifReservations, pref_notifCoupons,
                    pref_notifGroups, pref_notifReviews, pref_notifPromotions,
                    priv_location, priv_personalizedLearning, priv_mood, priv_usageData, priv_searchableByPhone,
                    priv_sensitiveData, photoUrl)
                VALUES ('u1', 'Ana', 'ana@ejemplo.com', 1, 'explorar', 50, 'Explorador', 0, 5,
                    'cafes', 100, 500, '', '', 'a_pie', 'sistema', 'km', 1, 1, 1, 1, 0, 1, 1, 0, 1, 0, 0, NULL)
                """.trimIndent()
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 4, true, MIGRATION_3_4).use { db ->
            db.query(
                "SELECT name, version, username, friendCode, priv_searchableByUser FROM user_profile WHERE id = 'u1'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Ana", cursor.getString(0))
                assertEquals(5L, cursor.getLong(1))
                assertTrue(cursor.isNull(2))
                assertTrue(cursor.isNull(3))
                assertEquals(1, cursor.getInt(4))
            }
        }
    }

    @Test
    fun migration4To5AddsGroupMessagesAndKeepsProfile() {
        helper.createDatabase(DB_NAME, 4).close()

        helper.runMigrationsAndValidate(DB_NAME, 5, true, MIGRATION_4_5).use { db ->
            db.execSQL(
                "INSERT INTO group_message (id, groupId, clientId, authorId, authorName, authorPhoto, system, " +
                    "text, deleted, sentAt, status) VALUES ('m1', 'g1', NULL, 'u1', 'Ana', NULL, 0, 'hola', 0, " +
                    "'2026-11-20T18:00:00Z', 'SENT')"
            )
            db.query("SELECT COUNT(*) FROM group_message").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migration5To6AddsOfflineTablesAndKeepsMessages() {
        helper.createDatabase(DB_NAME, 5).use { db ->
            db.execSQL(
                "INSERT INTO group_message (id, groupId, clientId, authorId, authorName, authorPhoto, system, " +
                    "text, deleted, sentAt, status) VALUES ('m1', 'g1', NULL, 'u1', 'Ana', NULL, 0, 'hola', 0, " +
                    "'2026-11-20T18:00:00Z', 'SENT')"
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 6, true, MIGRATION_5_6).use { db ->
            db.execSQL(
                "INSERT INTO offline_package (planId, planDate, json, etag, savedAt) " +
                    "VALUES ('p1', '2026-12-06', '{}', NULL, 0)"
            )
            db.execSQL(
                "INSERT INTO pending_action (clientId, type, planId, stopId, version, data, createdAt, status, " +
                    "message) VALUES ('c1', 'plan.editar', 'p1', NULL, 3, NULL, 1, 'PENDING', NULL)"
            )
            db.execSQL("INSERT INTO sync_state (id, cursor) VALUES (1, NULL)")
            db.query("SELECT COUNT(*) FROM group_message").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"
    }
}
