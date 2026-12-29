package com.example.budget.data.repository

import com.example.budget.data.local.dao.TransactionWithCategoryRow
import com.example.budget.data.local.entity.CategoryEntity
import com.example.budget.data.local.entity.GainGoalEntity
import com.example.budget.data.local.entity.GoalContributionEntity
import com.example.budget.data.local.entity.TransactionEntity
import com.example.budget.domain.model.Category
import com.example.budget.domain.model.GainGoal
import com.example.budget.domain.model.GoalContribution
import com.example.budget.domain.model.Transaction
import com.example.budget.domain.model.TransactionWithCategory
import java.time.LocalDate

internal fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorArgb = colorArgb,
    isPreset = isPreset,
    sortOrder = sortOrder,
    isArchived = isArchived,
)

internal fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    type = type,
    iconKey = iconKey,
    colorArgb = colorArgb,
    isPreset = isPreset,
    sortOrder = sortOrder,
    isArchived = isArchived,
)

internal fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = type,
    amountMinor = amountMinor,
    categoryId = categoryId,
    note = note,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAtMillis = createdAtMillis,
)

internal fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    type = type,
    amountMinor = amountMinor,
    categoryId = categoryId,
    note = note,
    dateEpochDay = date.toEpochDay(),
    createdAtMillis = createdAtMillis,
)

internal fun TransactionWithCategoryRow.toDomain(): TransactionWithCategory = TransactionWithCategory(
    transaction = transaction.toDomain(),
    category = category.toDomain(),
)

internal fun GainGoalEntity.toDomain(): GainGoal = GainGoal(
    id = id,
    name = name,
    targetMinor = targetMinor,
    createdAtMillis = createdAtMillis,
    isArchived = isArchived,
)

internal fun GainGoal.toEntity(): GainGoalEntity = GainGoalEntity(
    id = id,
    name = name,
    targetMinor = targetMinor,
    createdAtMillis = createdAtMillis,
    isArchived = isArchived,
)

internal fun GoalContributionEntity.toDomain(): GoalContribution = GoalContribution(
    id = id,
    goalId = goalId,
    amountMinor = amountMinor,
    date = LocalDate.ofEpochDay(dateEpochDay),
    note = note,
)

internal fun GoalContribution.toEntity(): GoalContributionEntity = GoalContributionEntity(
    id = id,
    goalId = goalId,
    amountMinor = amountMinor,
    dateEpochDay = date.toEpochDay(),
    note = note,
)
