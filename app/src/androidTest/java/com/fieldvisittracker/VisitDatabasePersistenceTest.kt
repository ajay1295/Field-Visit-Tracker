package com.fieldvisittracker

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fieldvisittracker.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VisitDatabasePersistenceTest {
    @Test fun visitAndPhotoPathSurviveClosingAndReopeningRoom() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "visit-persistence-test.db"
        context.deleteDatabase(databaseName)
        val expected = VisitFactory.create("Market", VisitOutcome.SUCCESSFUL, "Asked for manager", "/files/shop-photos/front.jpg", 100L)

        val firstOpen = openDatabase(context, databaseName)
        firstOpen.visitDao().insert(expected)
        firstOpen.close()

        val secondOpen = openDatabase(context, databaseName)
        try {
            val actual = secondOpen.visitDao().get(expected.id)
            assertEquals(expected, actual)
        } finally {
            secondOpen.close()
            context.deleteDatabase(databaseName)
        }
    }

    private fun openDatabase(context: Context, name: String): VisitDatabase =
        Room.databaseBuilder(context, VisitDatabase::class.java, name)
            .addMigrations(VisitDatabase.MIGRATION_1_2)
            .build()
}
