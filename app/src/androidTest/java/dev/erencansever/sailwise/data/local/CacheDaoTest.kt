package dev.erencansever.sailwise.data.local

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.erencansever.sailwise.data.local.entity.CachedDocumentEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CacheDaoTest {

    private lateinit var database: SailwiseDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SailwiseDatabase::class.java).build()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun upsertReplacesTheDocument() = runTest {
        val dao = database.cacheDao()
        assertNull(dao.get("routes"))

        dao.upsert(CachedDocumentEntity("routes", "[1]", 1), CachedDocumentEntity("status", "{}", 1))
        dao.upsert(CachedDocumentEntity("routes", "[2]", 2))

        assertEquals(CachedDocumentEntity("routes", "[2]", 2), dao.get("routes"))
        assertEquals("{}", dao.get("status")?.body)
    }
}
