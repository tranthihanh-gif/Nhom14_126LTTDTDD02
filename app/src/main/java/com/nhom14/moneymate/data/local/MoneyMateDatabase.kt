package com.nhom14.moneymate.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nhom14.moneymate.data.dao.AchievementDao
import com.nhom14.moneymate.data.dao.AppSettingsDao
import com.nhom14.moneymate.data.dao.BudgetDao
import com.nhom14.moneymate.data.dao.CategoryDao
import com.nhom14.moneymate.data.dao.SavingGoalDao
import com.nhom14.moneymate.data.dao.SavingTransactionDao
import com.nhom14.moneymate.data.dao.TransactionDao
import com.nhom14.moneymate.data.dao.UserDao
import com.nhom14.moneymate.data.entity.AchievementEntity
import com.nhom14.moneymate.data.entity.AppSettingsEntity
import com.nhom14.moneymate.data.entity.BudgetEntity
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTransactionEntity
import com.nhom14.moneymate.data.entity.TransactionEntity
import com.nhom14.moneymate.data.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        SavingGoalEntity::class,
        SavingTransactionEntity::class,
        AchievementEntity::class,
        AppSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MoneyMateDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingGoalDao(): SavingGoalDao
    abstract fun savingTransactionDao(): SavingTransactionDao
    abstract fun achievementDao(): AchievementDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: MoneyMateDatabase? = null

        fun getInstance(context: Context): MoneyMateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MoneyMateDatabase::class.java,
                    "money_mate_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
