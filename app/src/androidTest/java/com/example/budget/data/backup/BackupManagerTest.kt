package com.example.budget.data.backup

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.budget.data.createTestDatabase
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.data.local.entity.GainGoalEntity
import com.example.budget.data.local.entity.TransactionEntity
import com.example.budget.data.prefs.SettingsRepository
import com.example.budget.domain.model.ThemeMode
import com.example.budget.domain.model.TransactionType
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupManagerTest {
    private lateinit var scope: CoroutineScope
    private lateinit var dataStore: DataStore<Preferences>
    private lateinit var repository: SettingsRepository
    private lateinit var file: File
    private val databases = mutableListOf<BudgetDatabase>()

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        file = File(context.cacheDir, "backup-test-${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStore = PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
        repository = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        databases.forEach { it.close() }
        scope.cancel()
        file.delete()
    }

    private fun newDatabase(): BudgetDatabase =
        createTestDatabase().also { databases += it }

    private suspend fun seedRichData(database: BudgetDatabase) {
        val categoryDao = database.categoryDao()
        val food = categoryDao.getActiveByType(TransactionType.EXPENSE).first { it.name == "Food" }
        val partTime = categoryDao.getActiveByType(TransactionType.INCOME).first { it.name == "Part-time" }
        categoryDao.update(food.id, "Dining", "coffee", 0xFF00BFA5.toInt())
        val beauty = categoryDao.getActiveByType(TransactionType.EXPENSE).first { it.name == "Beauty" }
        categoryDao.archive(beauty.id)
        categoryDao.insert(
            CategoryEntity(
                name = "Coffee",
                type = TransactionType.EXPENSE,
                iconKey = "coffee",
                colorArgb = 0xFFFFA726.toInt(),
                isPreset = false,
                sortOrder = 14,
            ),
        )
        val today = LocalDate.of(2026, 12, 30).toEpochDay()
        database.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountMinor = 1500,
                categoryId = food.id,
                note = "Lunch",
                dateEpochDay = today,
                createdAtMillis = 10,
            ),
        )
        database.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.INCOME,
                amountMinor = 8000,
                categoryId = partTime.id,
                note = "Gig",
                dateEpochDay = today - 1,
                createdAtMillis = 20,
            ),
        )
        database.gainGoalDao().insert(
            GainGoalEntity(name = "Laptop", targetMinor = 500_00L, createdAtMillis = 30),
        )
        database.gainGoalDao().insert(
            GainGoalEntity(name = "Old goal", targetMinor = 10_00L, createdAtMillis = 5, isArchived = true),
        )
        repository.setCurrencyCode("SGD")
        repository.setThemeMode(ThemeMode.DARK)
    }

    @Test
    fun exportThenImport_restoresAllDataAndSettingsExactly() = runBlocking {
        val source = newDatabase()
        seedRichData(source)
        val exported = BackupManager(source, repository).exportJson()
        assertEquals(1, JSONObject(exported).getInt("version"))

        repository.setCurrencyCode("MYR")
        repository.setThemeMode(ThemeMode.LIGHT)
        val target = newDatabase()
        BackupManager(target, repository).importJson(exported)

        assertEquals(
            source.categoryDao().getAll().sortedBy { it.id },
            target.categoryDao().getAll().sortedBy { it.id },
        )
        assertEquals(
            source.transactionDao().getAll(),
            target.transactionDao().getAll(),
        )
        assertEquals(
            source.gainGoalDao().getAll(),
            target.gainGoalDao().getAll(),
        )
        assertEquals("SGD", repository.currencyCode.first())
        assertEquals(ThemeMode.DARK, repository.themeMode.first())
    }

    @Test
    fun import_replacesExistingData() = runBlocking {
        val source = newDatabase()
        seedRichData(source)
        val exported = BackupManager(source, repository).exportJson()

        val target = newDatabase()
        target.gainGoalDao().insert(GainGoalEntity(name = "Keep me?", targetMinor = 100, createdAtMillis = 1))
        target.transactionDao().insert(
            TransactionEntity(
                type = TransactionType.EXPENSE,
                amountMinor = 999,
                categoryId = target.categoryDao().getActiveByType(TransactionType.EXPENSE).first().id,
                note = "Should disappear",
                dateEpochDay = 1,
                createdAtMillis = 1,
            ),
        )

        BackupManager(target, repository).importJson(exported)

        assertEquals(source.categoryDao().getAll().size, target.categoryDao().getAll().size)
        assertEquals(2, target.transactionDao().getAll().size)
        assertTrue(target.transactionDao().getAll().none { it.note == "Should disappear" })
        assertEquals(2, target.gainGoalDao().getAll().size)
        assertTrue(target.gainGoalDao().getAll().none { it.name == "Keep me?" })
    }

    @Test
    fun invalidJson_throwsBackupFormatException_andLeavesDataUnchanged() = runBlocking {
        val database = newDatabase()
        seedRichData(database)
        val categoriesBefore = database.categoryDao().getAll()
        val transactionsBefore = database.transactionDao().getAll()
        val goalsBefore = database.gainGoalDao().getAll()

        try {
            BackupManager(database, repository).importJson("{ not valid json")
            fail("Expected BackupFormatException")
        } catch (expected: BackupFormatException) {
            assertNotNull(expected.message)
        }

        assertEquals(
            categoriesBefore.sortedBy { it.id },
            database.categoryDao().getAll().sortedBy { it.id },
        )
        assertEquals(transactionsBefore, database.transactionDao().getAll())
        assertEquals(goalsBefore, database.gainGoalDao().getAll())
        assertEquals("SGD", repository.currencyCode.first())
        assertEquals(ThemeMode.DARK, repository.themeMode.first())
    }

    @Test
    fun unsupportedVersion_isRejected() = runBlocking {
        val database = newDatabase()
        val transactionsBefore = database.transactionDao().getAll()
        val json = JSONObject()
            .put("version", 99)
            .put("categories", org.json.JSONArray())
            .put("transactions", org.json.JSONArray())
            .put("goals", org.json.JSONArray())
            .toString()

        try {
            BackupManager(database, repository).importJson(json)
            fail("Expected BackupFormatException")
        } catch (expected: BackupFormatException) {
            // expected
        }

        assertEquals(transactionsBefore, database.transactionDao().getAll())
        assertEquals(14, database.categoryDao().getActiveByType(TransactionType.EXPENSE).size)
    }

    @Test
    fun transactionWithUnknownCategory_isRejectedBeforeAnyChange() = runBlocking {
        val database = newDatabase()
        val categoriesBefore = database.categoryDao().getAll()
        val json = JSONObject().apply {
            put("version", 1)
            put("categories", org.json.JSONArray())
            put(
                "transactions",
                org.json.JSONArray().put(
                    JSONObject()
                        .put("id", 1)
                        .put("type", "EXPENSE")
                        .put("amountMinor", 500)
                        .put("categoryId", 999)
                        .put("note", "")
                        .put("dateEpochDay", 1)
                        .put("createdAtMillis", 1),
                ),
            )
            put("goals", org.json.JSONArray())
        }.toString()

        try {
            BackupManager(database, repository).importJson(json)
            fail("Expected BackupFormatException")
        } catch (expected: BackupFormatException) {
            assertTrue(expected.message!!.contains("category"))
        }

        assertEquals(categoriesBefore, database.categoryDao().getAll())
        assertTrue(database.transactionDao().getAll().isEmpty())
        assertNull(database.gainGoalDao().getAll().firstOrNull())
    }
}
