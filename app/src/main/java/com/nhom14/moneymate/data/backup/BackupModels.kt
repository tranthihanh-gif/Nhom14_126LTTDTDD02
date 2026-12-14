package com.nhom14.moneymate.data.backup

import com.nhom14.moneymate.data.entity.AchievementEntity
import com.nhom14.moneymate.data.entity.AppSettingsEntity
import com.nhom14.moneymate.data.entity.BudgetEntity
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTransactionEntity
import com.nhom14.moneymate.data.entity.TransactionEntity
import com.nhom14.moneymate.data.entity.UserEntity

data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val user: UserEntity,
    val settings: AppSettingsEntity?,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
    val budgets: List<BudgetEntity>,
    val savingGoals: List<SavingGoalEntity>,
    val savingTransactions: List<SavingTransactionEntity>,
    val achievements: List<AchievementEntity>
)

data class BackupOperationResult(
    val success: Boolean,
    val isRestore: Boolean,
    val title: String,
    val message: String,
    val summary: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
