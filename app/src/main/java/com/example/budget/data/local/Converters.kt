package com.example.budget.data.local

import androidx.room.TypeConverter
import com.example.budget.domain.model.TransactionType

/** Room type converters for storing enums as readable text. */
class Converters {
    /** Converts [TransactionType] to its stored name. */
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    /** Converts a stored name back to [TransactionType]. */
    @TypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)
}
