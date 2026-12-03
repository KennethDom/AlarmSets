package com.app.alarmsets.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.app.alarmsets.data.db.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Play no deja volver atrás: cada versión nueva de la base agrega aquí su prueba de migración. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test fun from1To2KeepsGroupsAndAddsDefaultIcon() {
        helper.createDatabase(DB, 1).use {
            it.execSQL("INSERT INTO groups (id, name, enabled, createdAt) VALUES (7, 'Trabajo', 1, 123)")
        }
        helper.runMigrationsAndValidate(DB, 2, true).use { db ->
            db.query("SELECT name, enabled, icon FROM groups WHERE id = 7").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals("Trabajo", c.getString(0))
                assertEquals(1, c.getInt(1))
                assertEquals("bell", c.getString(2))
            }
        }
    }

    private companion object {
        const val DB = "migration-test"
    }
}
