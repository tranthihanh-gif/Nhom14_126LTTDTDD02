package com.nhom14.moneymate.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.nhom14.moneymate.data.entity.AchievementEntity
import com.nhom14.moneymate.data.entity.AppSettingsEntity
import com.nhom14.moneymate.data.entity.BudgetEntity
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTransactionEntity
import com.nhom14.moneymate.data.entity.TransactionEntity
import com.nhom14.moneymate.data.entity.TransactionWithCategory
import com.nhom14.moneymate.data.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:identifier) OR LOWER(username) = LOWER(:identifier) LIMIT 1")
    suspend fun findByEmailOrUsername(identifier: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(:email)")
    suspend fun countByEmail(email: String): Int

    @Query("SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(:username)")
    suspend fun countByUsername(username: String): Int
}

@Dao
interface CategoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY id ASC")
    fun observeAll(userId: Long): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY id ASC")
    suspend fun getAllSync(userId: Long): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE userId = :userId AND type = :type ORDER BY id ASC")
    fun observeByType(userId: Long, type: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("DELETE FROM categories WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<TransactionEntity>)

    @Update
    suspend fun update(tx: TransactionEntity)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)

    @Transaction
    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY dateMillis DESC, id DESC")
    fun observeAllWithCategory(userId: Long): Flow<List<TransactionWithCategory>>

    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllSync(userId: Long): List<TransactionEntity>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getByIdWithCategory(id: Long): TransactionWithCategory?

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    fun observeByIdWithCategory(id: Long): Flow<TransactionWithCategory?>

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE userId = :userId AND type = 'INCOME'")
    suspend fun getTotalIncomeSync(userId: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM transactions WHERE userId = :userId AND type = 'EXPENSE'")
    suspend fun getTotalExpenseSync(userId: Long): Double
}

@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: BudgetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<BudgetEntity>)

    @Update
    suspend fun update(budget: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE userId = :userId AND month = :month AND year = :year")
    fun observeForMonth(userId: Long, month: Int, year: Int): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE userId = :userId AND month = :month AND year = :year")
    suspend fun getForMonthSync(userId: Long, month: Int, year: Int): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE userId = :userId")
    suspend fun getAllSync(userId: Long): List<BudgetEntity>

    @Query("SELECT * FROM budgets WHERE userId = :userId AND categoryId IS NULL AND month = :month AND year = :year LIMIT 1")
    suspend fun getTotalBudgetSync(userId: Long, month: Int, year: Int): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE userId = :userId AND categoryId = :categoryId AND month = :month AND year = :year LIMIT 1")
    suspend fun getCategoryBudgetSync(userId: Long, categoryId: Long, month: Int, year: Int): BudgetEntity?

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)
}

@Dao
interface SavingGoalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(goal: SavingGoalEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(goals: List<SavingGoalEntity>)

    @Update
    suspend fun update(goal: SavingGoalEntity)

    @Delete
    suspend fun delete(goal: SavingGoalEntity)

    @Query("DELETE FROM saving_goals WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)

    @Query("SELECT * FROM saving_goals WHERE userId = :userId ORDER BY isCompleted ASC, createdAt DESC")
    fun observeAll(userId: Long): Flow<List<SavingGoalEntity>>

    @Query("SELECT * FROM saving_goals WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getAllSync(userId: Long): List<SavingGoalEntity>

    @Query("SELECT * FROM saving_goals WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<SavingGoalEntity?>

    @Query("SELECT * FROM saving_goals WHERE id = :id LIMIT 1")
    suspend fun getByIdSync(id: Long): SavingGoalEntity?

    @Query("SELECT COALESCE(SUM(currentSavedAmount), 0.0) FROM saving_goals WHERE userId = :userId")
    suspend fun getTotalSavedSync(userId: Long): Double
}

@Dao
interface SavingTransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: SavingTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(txs: List<SavingTransactionEntity>)

    @Query("SELECT * FROM saving_transactions WHERE goalId = :goalId ORDER BY dateMillis DESC, id DESC")
    fun observeByGoal(goalId: Long): Flow<List<SavingTransactionEntity>>

    @Query("SELECT * FROM saving_transactions WHERE userId = :userId ORDER BY dateMillis DESC, id DESC")
    fun observeAll(userId: Long): Flow<List<SavingTransactionEntity>>

    @Query("SELECT * FROM saving_transactions WHERE userId = :userId ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllSync(userId: Long): List<SavingTransactionEntity>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM saving_transactions WHERE userId = :userId AND type = 'DEPOSIT'")
    suspend fun getTotalDepositsSync(userId: Long): Double

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM saving_transactions WHERE userId = :userId AND type = 'WITHDRAW'")
    suspend fun getTotalWithdrawalsSync(userId: Long): Double

    @Query("DELETE FROM saving_transactions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)
}

@Dao
interface AchievementDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(achievements: List<AchievementEntity>)

    @Update
    suspend fun update(achievement: AchievementEntity)

    @Query("SELECT * FROM achievements WHERE userId = :userId ORDER BY isUnlocked DESC, id ASC")
    fun observeAll(userId: Long): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements WHERE userId = :userId ORDER BY id ASC")
    suspend fun getAllSync(userId: Long): List<AchievementEntity>

    @Query("DELETE FROM achievements WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: Long)
}

@Dao
interface AppSettingsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: AppSettingsEntity)

    @Query("SELECT * FROM app_settings WHERE userId = :userId LIMIT 1")
    fun observe(userId: Long): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE userId = :userId LIMIT 1")
    suspend fun getSync(userId: Long): AppSettingsEntity?
}
