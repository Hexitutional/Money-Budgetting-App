package com.example.budget.data.backup

import androidx.room.withTransaction
import com.example.budget.data.local.BudgetDatabase
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.data.local.entity.GainGoalEntity
import com.example.budget.data.local.entity.TransactionEntity
import com.example.budget.data.prefs.SettingsRepository
import com.example.budget.domain.model.ThemeMode
import com.example.budget.domain.model.TransactionType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Thrown when an imported backup file is not valid; no data is changed when this is thrown. */
class BackupFormatException(message: String) : Exception(message)

/**
 * Exports and imports all app data as a JSON backup.
 *
 * The backup contains categories (including archived and customized presets), transactions,
 * gain goals and the currency/theme settings. Manual goal contributions are not exported because
 * goals are funded by income and the contribution table is unused.
 */
@Singleton
class BackupManager @Inject constructor(
    private val database: BudgetDatabase,
    private val settingsRepository: SettingsRepository,
) {
    /** Builds a pretty-printed JSON backup of all current data. */
    suspend fun exportJson(): String {
        val categories = database.categoryDao().getAll()
        val transactions = database.transactionDao().getAll()
        val goals = database.gainGoalDao().getAll()
        val root = JSONObject()
        root.put("version", FORMAT_VERSION)
        root.put("exportedAtMillis", System.currentTimeMillis())
        root.put(
            "settings",
            JSONObject().apply {
                put("currencyCode", settingsRepository.currencyCode.first())
                put("themeMode", settingsRepository.themeMode.first().name)
            },
        )
        root.put(
            "categories",
            JSONArray().apply {
                categories.forEach { put(categoryToJson(it)) }
            },
        )
        root.put(
            "transactions",
            JSONArray().apply {
                transactions.forEach { put(transactionToJson(it)) }
            },
        )
        root.put(
            "goals",
            JSONArray().apply {
                goals.forEach { put(goalToJson(it)) }
            },
        )
        return root.toString(2)
    }

    /**
     * Replaces all categories, transactions, goals and settings with the contents of [json].
     *
     * The whole file is validated before anything is modified, and the database replacement runs
     * in a single transaction so a failure leaves the previous data untouched.
     *
     * @throws BackupFormatException when the file is not a valid backup.
     */
    suspend fun importJson(json: String) {
        val backup = parse(json)
        database.withTransaction {
            val transactionDao = database.transactionDao()
            val categoryDao = database.categoryDao()
            val goalDao = database.gainGoalDao()
            transactionDao.clearAll()
            categoryDao.clearAll()
            goalDao.clearAll()
            // Explicit ids are preserved on insert so transactions keep their category references.
            backup.categories.forEach { categoryDao.insert(it) }
            backup.transactions.forEach { transactionDao.insert(it) }
            backup.goals.forEach { goalDao.insert(it) }
        }
        settingsRepository.setCurrencyCode(backup.currencyCode)
        settingsRepository.setThemeMode(backup.themeMode)
    }

    private data class ParsedBackup(
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionEntity>,
        val goals: List<GainGoalEntity>,
        val currencyCode: String,
        val themeMode: ThemeMode,
    )

    private fun categoryToJson(category: CategoryEntity) = JSONObject().apply {
        put("id", category.id)
        put("name", category.name)
        put("type", category.type.name)
        put("iconKey", category.iconKey)
        put("colorArgb", category.colorArgb)
        put("isPreset", category.isPreset)
        put("sortOrder", category.sortOrder)
        put("isArchived", category.isArchived)
    }

    private fun transactionToJson(transaction: TransactionEntity) = JSONObject().apply {
        put("id", transaction.id)
        put("type", transaction.type.name)
        put("amountMinor", transaction.amountMinor)
        put("categoryId", transaction.categoryId)
        put("note", transaction.note)
        put("dateEpochDay", transaction.dateEpochDay)
        put("createdAtMillis", transaction.createdAtMillis)
    }

    private fun goalToJson(goal: GainGoalEntity) = JSONObject().apply {
        put("id", goal.id)
        put("name", goal.name)
        put("targetMinor", goal.targetMinor)
        put("createdAtMillis", goal.createdAtMillis)
        put("isArchived", goal.isArchived)
    }

    private fun parse(json: String): ParsedBackup {
        try {
            val root = JSONObject(json)
            val version = root.optInt("version", -1)
            if (version != FORMAT_VERSION) {
                throw BackupFormatException("Unsupported backup version: $version")
            }

            val settings = root.optJSONObject("settings")
            val currencyCode = settings?.optString("currencyCode")
                ?.takeIf { it.isNotBlank() }
                ?: SettingsRepository.DEFAULT_CURRENCY
            val themeName = settings?.optString("themeMode")
            val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName }
                ?: ThemeMode.SYSTEM

            val categoriesArray = root.optJSONArray("categories")
                ?: throw BackupFormatException("Missing categories")
            val categories = (0 until categoriesArray.length()).map { index ->
                val obj = categoriesArray.optJSONObject(index)
                    ?: throw BackupFormatException("Invalid category at $index")
                val id = obj.requirePositiveLong("id")
                val name = obj.optString("name").trim()
                if (name.isEmpty()) throw BackupFormatException("Category $id has a blank name")
                CategoryEntity(
                    id = id,
                    name = name,
                    type = obj.requireTransactionType("type"),
                    iconKey = obj.optString("iconKey").ifBlank { "other" },
                    colorArgb = obj.optInt("colorArgb"),
                    isPreset = obj.optBoolean("isPreset", false),
                    sortOrder = obj.optInt("sortOrder", 0),
                    isArchived = obj.optBoolean("isArchived", false),
                )
            }
            val categoryIds = categories.map { it.id }.toSet()
            if (categoryIds.size != categories.size) {
                throw BackupFormatException("Duplicate category ids")
            }

            val transactionsArray = root.optJSONArray("transactions")
                ?: throw BackupFormatException("Missing transactions")
            val transactions = (0 until transactionsArray.length()).map { index ->
                val obj = transactionsArray.optJSONObject(index)
                    ?: throw BackupFormatException("Invalid transaction at $index")
                val id = obj.requirePositiveLong("id")
                val type = obj.requireTransactionType("type")
                val amountMinor = obj.optLong("amountMinor", 0L)
                if (amountMinor <= 0L) {
                    throw BackupFormatException("Transaction $id has a non-positive amount")
                }
                val categoryId = obj.requirePositiveLong("categoryId")
                if (categoryId !in categoryIds) {
                    throw BackupFormatException("Transaction $id references an unknown category")
                }
                TransactionEntity(
                    id = id,
                    type = type,
                    amountMinor = amountMinor,
                    categoryId = categoryId,
                    note = obj.optString("note"),
                    dateEpochDay = obj.optLong("dateEpochDay", Long.MIN_VALUE).also {
                        if (it == Long.MIN_VALUE) {
                            throw BackupFormatException("Transaction $id is missing its date")
                        }
                    },
                    createdAtMillis = obj.optLong("createdAtMillis", 0L),
                )
            }

            val goalsArray = root.optJSONArray("goals") ?: JSONArray()
            val goals = (0 until goalsArray.length()).map { index ->
                val obj = goalsArray.optJSONObject(index)
                    ?: throw BackupFormatException("Invalid goal at $index")
                val id = obj.requirePositiveLong("id")
                val name = obj.optString("name").trim()
                if (name.isEmpty()) throw BackupFormatException("Goal $id has a blank name")
                val targetMinor = obj.optLong("targetMinor", 0L)
                if (targetMinor <= 0L) {
                    throw BackupFormatException("Goal $id has a non-positive target")
                }
                GainGoalEntity(
                    id = id,
                    name = name,
                    targetMinor = targetMinor,
                    createdAtMillis = obj.optLong("createdAtMillis", 0L),
                    isArchived = obj.optBoolean("isArchived", false),
                )
            }

            return ParsedBackup(
                categories = categories,
                transactions = transactions,
                goals = goals,
                currencyCode = currencyCode,
                themeMode = themeMode,
            )
        } catch (e: BackupFormatException) {
            throw e
        } catch (e: JSONException) {
            throw BackupFormatException("Malformed JSON: ${e.message}")
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException("Invalid backup data: ${e.message}")
        }
    }

    private fun JSONObject.requirePositiveLong(key: String): Long {
        val value = optLong(key, 0L)
        if (value <= 0L) throw BackupFormatException("Invalid $key")
        return value
    }

    private fun JSONObject.requireTransactionType(key: String): TransactionType {
        val raw = optString(key)
        return TransactionType.entries.firstOrNull { it.name == raw }
            ?: throw BackupFormatException("Invalid $key: $raw")
    }

    private companion object {
        const val FORMAT_VERSION = 1
    }
}
