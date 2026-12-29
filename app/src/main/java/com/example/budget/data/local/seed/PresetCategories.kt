package com.example.budget.data.local.seed

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.budget.domain.model.TransactionType

/** Definition of a preset category seeded on first database creation. */
data class PresetCategory(
    val name: String,
    val type: TransactionType,
    val iconKey: String,
    val colorArgb: Int,
    val sortOrder: Int,
)

/** Fixed preset categories with a distinct colour palette per transaction type. */
object PresetCategories {
    /** Preset expense categories, in display order. */
    val expense: List<PresetCategory> = listOf(
        PresetCategory("Food", TransactionType.EXPENSE, "food", 0xFFFF6F61.toInt(), 0),
        PresetCategory("Gas", TransactionType.EXPENSE, "gas", 0xFFFFB300.toInt(), 1),
        PresetCategory("Transport", TransactionType.EXPENSE, "transport", 0xFF29B6F6.toInt(), 2),
        PresetCategory("Shopping", TransactionType.EXPENSE, "shopping", 0xFFAB47BC.toInt(), 3),
        PresetCategory("Phone", TransactionType.EXPENSE, "phone", 0xFF00BFA5.toInt(), 4),
        PresetCategory("Bills", TransactionType.EXPENSE, "bills", 0xFFE53935.toInt(), 5),
        PresetCategory("Entertainment", TransactionType.EXPENSE, "entertainment", 0xFFEC407A.toInt(), 6),
        PresetCategory("Education", TransactionType.EXPENSE, "education", 0xFF5C6BC0.toInt(), 7),
        PresetCategory("Health", TransactionType.EXPENSE, "health", 0xFF43A047.toInt(), 8),
        PresetCategory("Beauty", TransactionType.EXPENSE, "beauty", 0xFFD4E157.toInt(), 9),
        PresetCategory("Sports", TransactionType.EXPENSE, "sports", 0xFFFFA726.toInt(), 10),
        PresetCategory("Social", TransactionType.EXPENSE, "social", 0xFF8D6E63.toInt(), 11),
        PresetCategory("Tools", TransactionType.EXPENSE, "tools", 0xFF78909C.toInt(), 12),
        PresetCategory("Other", TransactionType.EXPENSE, "other", 0xFFBDBDBD.toInt(), 13),
    )

    /** Preset income categories, in display order. */
    val income: List<PresetCategory> = listOf(
        PresetCategory("Part-time", TransactionType.INCOME, "part_time", 0xFF4DB6AC.toInt(), 0),
        PresetCategory("Allowance", TransactionType.INCOME, "allowance", 0xFF9CCC65.toInt(), 1),
        PresetCategory("Salary", TransactionType.INCOME, "salary", 0xFF7E57C2.toInt(), 2),
        PresetCategory("Other", TransactionType.INCOME, "other_income", 0xFF90A4AE.toInt(), 3),
    )

    /** All preset categories. */
    val all: List<PresetCategory> = expense + income
}

/** Seeds [PresetCategories] once when the database is first created. */
object PresetSeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        PresetCategories.all.forEach { category ->
            db.execSQL(
                """
                INSERT INTO categories (name, type, iconKey, colorArgb, isPreset, sortOrder, isArchived)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                arrayOf(
                    category.name,
                    category.type.name,
                    category.iconKey,
                    category.colorArgb,
                    1,
                    category.sortOrder,
                    0,
                ),
            )
        }
    }
}
