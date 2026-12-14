package com.nhom14.moneymate.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.GsonBuilder
import com.nhom14.moneymate.data.backup.BackupOperationResult
import com.nhom14.moneymate.data.backup.BackupPayload
import com.nhom14.moneymate.data.entity.AchievementEntity
import com.nhom14.moneymate.data.entity.AppSettingsEntity
import com.nhom14.moneymate.data.entity.BudgetEntity
import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.FinancialSummary
import com.nhom14.moneymate.data.entity.FlowerType
import com.nhom14.moneymate.data.entity.PetState
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTransactionEntity
import com.nhom14.moneymate.data.entity.SavingTxType
import com.nhom14.moneymate.data.entity.TransactionEntity
import com.nhom14.moneymate.data.entity.TransactionType
import com.nhom14.moneymate.data.entity.TransactionWithCategory
import com.nhom14.moneymate.data.entity.UserEntity
import com.nhom14.moneymate.data.entity.progressPercent
import com.nhom14.moneymate.data.local.MoneyMateDatabase
import com.nhom14.moneymate.utils.FormatUtils
import com.nhom14.moneymate.utils.PetEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

class MoneyMateRepository(
    private val context: Context,
    private val db: MoneyMateDatabase
) {
    private val userDao = db.userDao()
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val budgetDao = db.budgetDao()
    private val savingGoalDao = db.savingGoalDao()
    private val savingTxDao = db.savingTransactionDao()
    private val achievementDao = db.achievementDao()
    private val settingsDao = db.appSettingsDao()
    private val gson = GsonBuilder().setPrettyPrinting().create()

    // ==================== AUTH & DEMO SEED ====================

    suspend fun ensureDemoAccountSeeded() = withContext(Dispatchers.IO) {
        val existing = userDao.findByEmailOrUsername("demo@gmail.com")
        if (existing != null) return@withContext

        db.withTransaction {
            val now = System.currentTimeMillis()
            val (curMonth, curYear) = FormatUtils.currentMonthYear()

            val userId = userDao.insert(
                UserEntity(
                    fullName = "Nguyễn Minh An",
                    email = "demo@gmail.com",
                    username = "minhan",
                    passwordHash = FormatUtils.hashPassword("Money123@"),
                    initialBalance = 12_800_000.0,
                    isSetupCompleted = true,
                    createdAt = now
                )
            )

            settingsDao.upsert(
                AppSettingsEntity(
                    userId = userId,
                    currencyCode = "VND",
                    reminderEnabled = true,
                    reminderHour = 20,
                    reminderMinute = 0,
                    darkMode = false
                )
            )

            val catFood = categoryDao.insert(CategoryEntity(userId = userId, name = "Ăn uống", type = TransactionType.EXPENSE, iconKey = "ic_cat_food", colorHex = "#FF6B81", isDefault = true))
            val catTransport = categoryDao.insert(CategoryEntity(userId = userId, name = "Di chuyển", type = TransactionType.EXPENSE, iconKey = "ic_cat_transport", colorHex = "#4DA6FF", isDefault = true))
            val catStudy = categoryDao.insert(CategoryEntity(userId = userId, name = "Học tập", type = TransactionType.EXPENSE, iconKey = "ic_cat_study", colorHex = "#8B5CF6", isDefault = true))
            val catShopping = categoryDao.insert(CategoryEntity(userId = userId, name = "Mua sắm", type = TransactionType.EXPENSE, iconKey = "ic_cat_shopping", colorHex = "#FFA502", isDefault = true))
            val catFun = categoryDao.insert(CategoryEntity(userId = userId, name = "Giải trí", type = TransactionType.EXPENSE, iconKey = "ic_cat_entertainment", colorHex = "#009B95", isDefault = true))
            val catBill = categoryDao.insert(CategoryEntity(userId = userId, name = "Hóa đơn", type = TransactionType.EXPENSE, iconKey = "ic_cat_bill", colorHex = "#2ED573", isDefault = true))
            val catHealth = categoryDao.insert(CategoryEntity(userId = userId, name = "Sức khỏe", type = TransactionType.EXPENSE, iconKey = "ic_cat_health", colorHex = "#EC4899", isDefault = true))
            categoryDao.insert(CategoryEntity(userId = userId, name = "Khác", type = TransactionType.EXPENSE, iconKey = "ic_cat_other", colorHex = "#64748B", isDefault = true))

            val catSalary = categoryDao.insert(CategoryEntity(userId = userId, name = "Tiền lương / Gia đình", type = TransactionType.INCOME, iconKey = "ic_cat_salary", colorHex = "#16A34A", isDefault = true))
            categoryDao.insert(CategoryEntity(userId = userId, name = "Thưởng", type = TransactionType.INCOME, iconKey = "ic_cat_gift", colorHex = "#0EA5E9", isDefault = true))
            categoryDao.insert(CategoryEntity(userId = userId, name = "Thu nhập khác", type = TransactionType.INCOME, iconKey = "ic_cat_other", colorHex = "#009B95", isDefault = true))

            fun daysAgo(days: Int): Long {
                return Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_MONTH, -days)
                }.timeInMillis
            }

            // Sample transactions matching screenshots: Income 5.000.000 đ, Expense 2.350.000 đ
            transactionDao.insertAll(
                listOf(
                    TransactionEntity(userId = userId, categoryId = catSalary, type = TransactionType.INCOME, amount = 5_000_000.0, dateMillis = daysAgo(12), note = "Lương thực tập & trợ cấp tháng $curMonth"),
                    TransactionEntity(userId = userId, categoryId = catFood, type = TransactionType.EXPENSE, amount = 550_000.0, dateMillis = daysAgo(10), note = "Ăn trưa & đi chợ tuần 1"),
                    TransactionEntity(userId = userId, categoryId = catTransport, type = TransactionType.EXPENSE, amount = 300_000.0, dateMillis = daysAgo(8), note = "Đổ xăng & gửi xe tháng"),
                    TransactionEntity(userId = userId, categoryId = catStudy, type = TransactionType.EXPENSE, amount = 300_000.0, dateMillis = daysAgo(6), note = "Giáo trình Android & sách"),
                    TransactionEntity(userId = userId, categoryId = catFun, type = TransactionType.EXPENSE, amount = 350_000.0, dateMillis = daysAgo(4), note = "Xem phim & cà phê nhóm"),
                    TransactionEntity(userId = userId, categoryId = catFood, type = TransactionType.EXPENSE, amount = 350_000.0, dateMillis = daysAgo(2), note = "Ăn tối cùng bạn bè"),
                    TransactionEntity(userId = userId, categoryId = catShopping, type = TransactionType.EXPENSE, amount = 500_000.0, dateMillis = daysAgo(1), note = "Mua đồ dùng cá nhân")
                )
            )

            // Budgets: Total 4.000.000 đ, Food 1.000.000 (90% -> Lo lắng), Shopping 400.000 (125% -> Vượt mức), Transport 500.000, Study 500.000, Fun 600.000, Bill 500.000, Health 500.000
            budgetDao.insertAll(
                listOf(
                    BudgetEntity(userId = userId, categoryId = null, month = curMonth, year = curYear, limitAmount = 4_000_000.0),
                    BudgetEntity(userId = userId, categoryId = catFood, month = curMonth, year = curYear, limitAmount = 1_000_000.0),
                    BudgetEntity(userId = userId, categoryId = catTransport, month = curMonth, year = curYear, limitAmount = 500_000.0),
                    BudgetEntity(userId = userId, categoryId = catStudy, month = curMonth, year = curYear, limitAmount = 500_000.0),
                    BudgetEntity(userId = userId, categoryId = catShopping, month = curMonth, year = curYear, limitAmount = 400_000.0),
                    BudgetEntity(userId = userId, categoryId = catFun, month = curMonth, year = curYear, limitAmount = 600_000.0),
                    BudgetEntity(userId = userId, categoryId = catBill, month = curMonth, year = curYear, limitAmount = 500_000.0),
                    BudgetEntity(userId = userId, categoryId = catHealth, month = curMonth, year = curYear, limitAmount = 500_000.0)
                )
            )

            // Sample TREE SAVES goals matching screenshot 2 (Total saved = 9.800.000 đ; Available = 12.8M + 5M - 2.35M - 9.8M = 5.650.000 đ!)
            val calFuture = Calendar.getInstance().apply { add(Calendar.MONTH, 4) }.timeInMillis
            val goalLaptop = savingGoalDao.insert(
                SavingGoalEntity(
                    userId = userId,
                    name = "Mua laptop",
                    targetAmount = 6_000_000.0,
                    currentSavedAmount = 3_600_000.0,
                    flowerType = FlowerType.TULIP.key,
                    startDateMillis = daysAgo(30),
                    targetDateMillis = calFuture,
                    isCompleted = false
                )
            )
            val goalDaLat = savingGoalDao.insert(
                SavingGoalEntity(
                    userId = userId,
                    name = "Chuyến đi Đà Lạt",
                    targetAmount = 4_000_000.0,
                    currentSavedAmount = 1_200_000.0,
                    flowerType = FlowerType.SUNFLOWER.key,
                    startDateMillis = daysAgo(20),
                    targetDateMillis = calFuture,
                    isCompleted = false
                )
            )
            val goalEmergency = savingGoalDao.insert(
                SavingGoalEntity(
                    userId = userId,
                    name = "Quỹ dự phòng",
                    targetAmount = 5_000_000.0,
                    currentSavedAmount = 2_000_000.0,
                    flowerType = FlowerType.DAISY.key,
                    startDateMillis = daysAgo(25),
                    targetDateMillis = calFuture,
                    isCompleted = false
                )
            )
            val goalPhone = savingGoalDao.insert(
                SavingGoalEntity(
                    userId = userId,
                    name = "Mua điện thoại",
                    targetAmount = 3_000_000.0,
                    currentSavedAmount = 3_000_000.0,
                    flowerType = FlowerType.ROSE.key,
                    startDateMillis = daysAgo(45),
                    targetDateMillis = daysAgo(3),
                    isCompleted = true,
                    completedAtMillis = daysAgo(3)
                )
            )

            savingTxDao.insertAll(
                listOf(
                    SavingTransactionEntity(userId = userId, goalId = goalLaptop, type = SavingTxType.DEPOSIT, amount = 2_000_000.0, dateMillis = daysAgo(25), note = "Tiết kiệm đầu kỳ"),
                    SavingTransactionEntity(userId = userId, goalId = goalLaptop, type = SavingTxType.DEPOSIT, amount = 1_600_000.0, dateMillis = daysAgo(7), note = "Trích tiền làm thêm"),
                    SavingTransactionEntity(userId = userId, goalId = goalDaLat, type = SavingTxType.DEPOSIT, amount = 1_200_000.0, dateMillis = daysAgo(14), note = "Góp quỹ du lịch"),
                    SavingTransactionEntity(userId = userId, goalId = goalEmergency, type = SavingTxType.DEPOSIT, amount = 2_000_000.0, dateMillis = daysAgo(18), note = "Quỹ an toàn cá nhân"),
                    SavingTransactionEntity(userId = userId, goalId = goalPhone, type = SavingTxType.DEPOSIT, amount = 3_000_000.0, dateMillis = daysAgo(3), note = "Hoàn thành mục tiêu mua điện thoại!")
                )
            )

            seedDefaultAchievements(userId)
            evaluateAchievementsInternal(userId)
        }
    }

    private suspend fun seedDefaultAchievements(userId: Long) {
        val defaults = listOf(
            AchievementEntity(userId = userId, code = "FIRST_SEED", title = "Người gieo hạt", description = "Tạo mục tiêu tiết kiệm đầu tiên", iconKey = "seed"),
            AchievementEntity(userId = userId, code = "FIRST_DEPOSIT", title = "Tưới nước đầu tiên", description = "Thực hiện giao dịch gửi tiết kiệm đầu tiên", iconKey = "water"),
            AchievementEntity(userId = userId, code = "FIRST_BLOOM", title = "Hoa nở rộ", description = "Hoàn thành 100% một mục tiêu tiết kiệm", iconKey = "bloom"),
            AchievementEntity(userId = userId, code = "SAVER_5M", title = "Quỹ 5 triệu", description = "Tổng tiền tiết kiệm đạt 5.000.000 đ", iconKey = "trophy"),
            AchievementEntity(userId = userId, code = "GARDEN_3", title = "Khu vườn xanh", description = "Chăm sóc từ 3 mục tiêu tiết kiệm trở lên", iconKey = "garden"),
            AchievementEntity(userId = userId, code = "TX_5", title = "Ghi chép chăm chỉ", description = "Ghi nhận từ 5 giao dịch thu chi trở lên", iconKey = "star")
        )
        achievementDao.insertAll(defaults)
    }

    suspend fun login(identifier: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val trimmed = identifier.trim()
        if (trimmed.isEmpty() || password.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập đầy đủ thông tin đăng nhập."))
        }
        val user = userDao.findByEmailOrUsername(trimmed)
            ?: return@withContext Result.failure(IllegalArgumentException("Không tìm thấy tài khoản này."))
        val hashed = FormatUtils.hashPassword(password)
        if (user.passwordHash != hashed) {
            return@withContext Result.failure(IllegalArgumentException("Mật khẩu không chính xác."))
        }
        Result.success(user)
    }

    suspend fun register(
        fullName: String,
        email: String,
        username: String,
        password: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        val cleanUser = username.trim().lowercase()

        if (cleanName.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập họ tên."))
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) return@withContext Result.failure(IllegalArgumentException("Email không hợp lệ."))
        if (cleanUser.length < 3) return@withContext Result.failure(IllegalArgumentException("Tên đăng nhập phải có ít nhất 3 ký tự."))
        if (password.length < 6) return@withContext Result.failure(IllegalArgumentException("Mật khẩu phải có ít nhất 6 ký tự."))

        if (userDao.countByEmail(cleanEmail) > 0) {
            return@withContext Result.failure(IllegalArgumentException("Email này đã được đăng ký."))
        }
        if (userDao.countByUsername(cleanUser) > 0) {
            return@withContext Result.failure(IllegalArgumentException("Tên đăng nhập này đã tồn tại."))
        }

        val user = db.withTransaction {
            val id = userDao.insert(
                UserEntity(
                    fullName = cleanName,
                    email = cleanEmail,
                    username = cleanUser,
                    passwordHash = FormatUtils.hashPassword(password),
                    initialBalance = 0.0,
                    isSetupCompleted = false
                )
            )
            settingsDao.upsert(AppSettingsEntity(userId = id))
            seedDefaultAchievements(id)
            userDao.getById(id)!!
        }
        Result.success(user)
    }

    suspend fun completeInitialSetup(
        userId: Long,
        currencyCode: String,
        initialBalance: Double,
        selectedDefaultExpenseNames: Set<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (initialBalance < 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Số dư ban đầu không được âm."))
        }
        db.withTransaction {
            val user = userDao.getById(userId) ?: return@withTransaction
            userDao.update(user.copy(initialBalance = initialBalance, isSetupCompleted = true))

            val existingSettings = settingsDao.getSync(userId) ?: AppSettingsEntity(userId = userId)
            settingsDao.upsert(existingSettings.copy(currencyCode = currencyCode))

            val existingCategories = categoryDao.getAllSync(userId)
            if (existingCategories.isEmpty()) {
                val allDefaults = listOf(
                    CategoryEntity(userId = userId, name = "Ăn uống", type = TransactionType.EXPENSE, iconKey = "ic_cat_food", colorHex = "#FF6B81", isDefault = true),
                    CategoryEntity(userId = userId, name = "Di chuyển", type = TransactionType.EXPENSE, iconKey = "ic_cat_transport", colorHex = "#4DA6FF", isDefault = true),
                    CategoryEntity(userId = userId, name = "Học tập", type = TransactionType.EXPENSE, iconKey = "ic_cat_study", colorHex = "#8B5CF6", isDefault = true),
                    CategoryEntity(userId = userId, name = "Mua sắm", type = TransactionType.EXPENSE, iconKey = "ic_cat_shopping", colorHex = "#FFA502", isDefault = true),
                    CategoryEntity(userId = userId, name = "Giải trí", type = TransactionType.EXPENSE, iconKey = "ic_cat_entertainment", colorHex = "#009B95", isDefault = true),
                    CategoryEntity(userId = userId, name = "Hóa đơn", type = TransactionType.EXPENSE, iconKey = "ic_cat_bill", colorHex = "#2ED573", isDefault = true),
                    CategoryEntity(userId = userId, name = "Sức khỏe", type = TransactionType.EXPENSE, iconKey = "ic_cat_health", colorHex = "#EC4899", isDefault = true),
                    CategoryEntity(userId = userId, name = "Khác", type = TransactionType.EXPENSE, iconKey = "ic_cat_other", colorHex = "#64748B", isDefault = true)
                )
                val chosenExpense = allDefaults.filter { selectedDefaultExpenseNames.isEmpty() || it.name in selectedDefaultExpenseNames }
                    .ifEmpty { allDefaults }
                val defaultIncome = listOf(
                    CategoryEntity(userId = userId, name = "Tiền lương", type = TransactionType.INCOME, iconKey = "ic_cat_salary", colorHex = "#16A34A", isDefault = true),
                    CategoryEntity(userId = userId, name = "Thưởng", type = TransactionType.INCOME, iconKey = "ic_cat_gift", colorHex = "#0EA5E9", isDefault = true),
                    CategoryEntity(userId = userId, name = "Thu nhập khác", type = TransactionType.INCOME, iconKey = "ic_cat_other", colorHex = "#009B95", isDefault = true)
                )
                categoryDao.insertAll(chosenExpense + defaultIncome)
            }
        }
        Result.success(Unit)
    }

    fun observeUser(userId: Long): Flow<UserEntity?> = userDao.observeById(userId)

    suspend fun getUserSync(userId: Long): UserEntity? = withContext(Dispatchers.IO) { userDao.getById(userId) }

    suspend fun updateUserFullName(userId: Long, newName: String): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Họ tên không được để trống."))
        val user = userDao.getById(userId) ?: return@withContext Result.failure(IllegalStateException("Không tìm thấy người dùng."))
        userDao.update(user.copy(fullName = clean))
        Result.success(Unit)
    }

    // ==================== FINANCIAL SUMMARY (SINGLE SOURCE OF TRUTH) ====================

    fun observeFinancialSummary(userId: Long, month: Int, year: Int): Flow<FinancialSummary> {
        val (monthStart, monthEnd) = FormatUtils.monthRangeMillis(month, year)
        return combine(
            userDao.observeById(userId),
            transactionDao.observeAllWithCategory(userId),
            savingTxDao.observeAll(userId)
        ) { user, txs, savingTxs ->
            val initial = user?.initialBalance ?: 0.0
            val totalIncome = txs.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amount }
            val totalExpense = txs.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amount }
            val totalDeposits = savingTxs.filter { it.type == SavingTxType.DEPOSIT }.sumOf { it.amount }
            val totalWithdrawals = savingTxs.filter { it.type == SavingTxType.WITHDRAW }.sumOf { it.amount }
            val totalSaved = (totalDeposits - totalWithdrawals).coerceAtLeast(0.0)
            val availableBalance = initial + totalIncome - totalExpense - totalDeposits + totalWithdrawals
            val totalAssets = availableBalance + totalSaved

            val monthTxs = txs.filter { it.transaction.dateMillis in monthStart..monthEnd }
            val monthIncome = monthTxs.filter { it.transaction.type == TransactionType.INCOME }.sumOf { it.transaction.amount }
            val monthExpense = monthTxs.filter { it.transaction.type == TransactionType.EXPENSE }.sumOf { it.transaction.amount }

            FinancialSummary(
                initialBalance = initial,
                totalIncome = totalIncome,
                totalExpense = totalExpense,
                totalSaved = totalSaved,
                availableBalance = availableBalance,
                totalAssets = totalAssets,
                monthIncome = monthIncome,
                monthExpense = monthExpense
            )
        }
    }

    suspend fun getAvailableBalanceSync(userId: Long): Double = withContext(Dispatchers.IO) {
        val user = userDao.getById(userId) ?: return@withContext 0.0
        val income = transactionDao.getTotalIncomeSync(userId)
        val expense = transactionDao.getTotalExpenseSync(userId)
        val deposits = savingTxDao.getTotalDepositsSync(userId)
        val withdrawals = savingTxDao.getTotalWithdrawalsSync(userId)
        user.initialBalance + income - expense - deposits + withdrawals
    }

    // ==================== CATEGORIES ====================

    fun observeCategories(userId: Long): Flow<List<CategoryEntity>> = categoryDao.observeAll(userId)

    fun observeCategoriesByType(userId: Long, type: String): Flow<List<CategoryEntity>> =
        categoryDao.observeByType(userId, type)

    suspend fun getCategoryById(id: Long): CategoryEntity? = withContext(Dispatchers.IO) { categoryDao.getById(id) }

    suspend fun saveCategory(category: CategoryEntity): Result<Long> = withContext(Dispatchers.IO) {
        if (category.name.trim().isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập tên danh mục."))
        }
        val clean = category.copy(name = category.name.trim())
        val id = if (clean.id == 0L) {
            categoryDao.insert(clean)
        } else {
            categoryDao.update(clean)
            clean.id
        }
        Result.success(id)
    }

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> = withContext(Dispatchers.IO) {
        val txCount = transactionDao.countByCategory(category.id)
        if (txCount > 0) {
            return@withContext Result.failure(
                IllegalStateException("Danh mục \"${category.name}\" đang được sử dụng bởi $txCount giao dịch nên không thể xóa. Vui lòng chuyển hoặc xóa các giao dịch liên quan trước.")
            )
        }
        categoryDao.delete(category)
        Result.success(Unit)
    }

    // ==================== TRANSACTIONS ====================

    fun observeTransactions(userId: Long): Flow<List<TransactionWithCategory>> =
        transactionDao.observeAllWithCategory(userId)

    fun observeTransactionById(id: Long): Flow<TransactionWithCategory?> =
        transactionDao.observeByIdWithCategory(id)

    suspend fun getTransactionById(id: Long): TransactionWithCategory? =
        withContext(Dispatchers.IO) { transactionDao.getByIdWithCategory(id) }

    suspend fun addTransaction(
        userId: Long,
        categoryId: Long,
        type: String,
        amount: Double,
        dateMillis: Long,
        note: String
    ): Result<Pair<Long, CategoryBudgetStatus?>> = withContext(Dispatchers.IO) {
        if (amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Số tiền giao dịch phải lớn hơn 0."))
        }
        val category = categoryDao.getById(categoryId)
            ?: return@withContext Result.failure(IllegalArgumentException("Vui lòng chọn danh mục hợp lệ."))

        val txId = transactionDao.insert(
            TransactionEntity(
                userId = userId,
                categoryId = categoryId,
                type = type,
                amount = amount,
                dateMillis = dateMillis,
                note = note.trim()
            )
        )
        evaluateAchievementsInternal(userId)

        // Check if this expense triggered a >= 80% budget warning for PET alert
        val warningStatus = if (type == TransactionType.EXPENSE) {
            checkCategoryBudgetWarning(userId, category, dateMillis)
        } else null

        Result.success(Pair(txId, warningStatus))
    }

    suspend fun updateTransaction(tx: TransactionEntity): Result<CategoryBudgetStatus?> = withContext(Dispatchers.IO) {
        if (tx.amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Số tiền giao dịch phải lớn hơn 0."))
        }
        transactionDao.update(tx.copy(note = tx.note.trim()))
        val category = categoryDao.getById(tx.categoryId)
        val warning = if (tx.type == TransactionType.EXPENSE && category != null) {
            checkCategoryBudgetWarning(tx.userId, category, tx.dateMillis)
        } else null
        Result.success(warning)
    }

    suspend fun deleteTransaction(id: Long): Result<Unit> = withContext(Dispatchers.IO) {
        transactionDao.deleteById(id)
        Result.success(Unit)
    }

    private suspend fun checkCategoryBudgetWarning(
        userId: Long,
        category: CategoryEntity,
        dateMillis: Long
    ): CategoryBudgetStatus? {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val budget = budgetDao.getCategoryBudgetSync(userId, category.id, month, year) ?: return null
        if (budget.limitAmount <= 0.0) return null

        val (start, end) = FormatUtils.monthRangeMillis(month, year)
        val spent = transactionDao.getAllSync(userId)
            .filter { it.type == TransactionType.EXPENSE && it.categoryId == category.id && it.dateMillis in start..end }
            .sumOf { it.amount }
        val status = CategoryBudgetStatus(category, budget.id, budget.limitAmount, spent)
        return if (status.usagePercent >= 80.0) status else null
    }

    // ==================== BUDGETS & PET ====================

    fun observeBudgetStatuses(userId: Long, month: Int, year: Int): Flow<List<CategoryBudgetStatus>> {
        val (start, end) = FormatUtils.monthRangeMillis(month, year)
        return combine(
            categoryDao.observeByType(userId, TransactionType.EXPENSE),
            budgetDao.observeForMonth(userId, month, year),
            transactionDao.observeAllWithCategory(userId)
        ) { expenseCategories, budgets, txs ->
            val monthExpenses = txs.filter {
                it.transaction.type == TransactionType.EXPENSE && it.transaction.dateMillis in start..end
            }
            val totalSpent = monthExpenses.sumOf { it.transaction.amount }
            val totalBudget = budgets.firstOrNull { it.categoryId == null }

            val list = mutableListOf<CategoryBudgetStatus>()
            list.add(
                CategoryBudgetStatus(
                    category = null,
                    budgetId = totalBudget?.id,
                    limitAmount = totalBudget?.limitAmount ?: 0.0,
                    spentAmount = totalSpent
                )
            )
            expenseCategories.forEach { cat ->
                val catBudget = budgets.firstOrNull { it.categoryId == cat.id }
                val catSpent = monthExpenses.filter { it.transaction.categoryId == cat.id }.sumOf { it.transaction.amount }
                list.add(
                    CategoryBudgetStatus(
                        category = cat,
                        budgetId = catBudget?.id,
                        limitAmount = catBudget?.limitAmount ?: 0.0,
                        spentAmount = catSpent
                    )
                )
            }
            list
        }
    }

    suspend fun saveBudgetsForMonth(
        userId: Long,
        month: Int,
        year: Int,
        totalLimit: Double,
        categoryLimits: Map<Long, Double>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (totalLimit < 0.0 || categoryLimits.values.any { it < 0.0 }) {
            return@withContext Result.failure(IllegalArgumentException("Hạn mức ngân sách không được là số âm."))
        }
        db.withTransaction {
            // Total monthly budget
            val existingTotal = budgetDao.getTotalBudgetSync(userId, month, year)
            if (totalLimit > 0.0) {
                if (existingTotal != null) {
                    budgetDao.update(existingTotal.copy(limitAmount = totalLimit))
                } else {
                    budgetDao.insert(BudgetEntity(userId = userId, categoryId = null, month = month, year = year, limitAmount = totalLimit))
                }
            } else if (existingTotal != null) {
                budgetDao.deleteById(existingTotal.id)
            }

            // Category budgets
            for ((catId, limit) in categoryLimits) {
                val existing = budgetDao.getCategoryBudgetSync(userId, catId, month, year)
                if (limit > 0.0) {
                    if (existing != null) {
                        budgetDao.update(existing.copy(limitAmount = limit))
                    } else {
                        budgetDao.insert(BudgetEntity(userId = userId, categoryId = catId, month = month, year = year, limitAmount = limit))
                    }
                } else if (existing != null) {
                    budgetDao.deleteById(existing.id)
                }
            }
        }
        Result.success(Unit)
    }

    fun observePetState(userId: Long, month: Int, year: Int, focusedCategoryId: Long? = null): Flow<PetState> {
        return combine(
            observeBudgetStatuses(userId, month, year),
            savingGoalDao.observeAll(userId),
            transactionDao.observeAllWithCategory(userId)
        ) { statuses, goals, txs ->
            // Prefer category-level statuses for PET evaluation, falling back to total budget if only total is set
            val categoryOnly = statuses.filter { it.category != null && it.limitAmount > 0.0 }
            val evaluationSet = if (categoryOnly.isNotEmpty()) categoryOnly else statuses.filter { it.limitAmount > 0.0 }
            val completedGoals = goals.count { it.isCompleted || it.progressPercent() >= 100.0 }
            PetEvaluator.evaluate(
                statuses = evaluationSet,
                completedGoalsCount = completedGoals,
                totalTransactionsCount = txs.size,
                focusedCategoryId = focusedCategoryId
            ).copy(categoryStatuses = statuses.filter { it.category != null })
        }
    }

    // ==================== TREE SAVES (GOALS + INTERNAL TRANSFERS) ====================

    fun observeSavingGoals(userId: Long): Flow<List<SavingGoalEntity>> = savingGoalDao.observeAll(userId)

    fun observeSavingGoalById(goalId: Long): Flow<SavingGoalEntity?> = savingGoalDao.observeById(goalId)

    fun observeSavingTransactionsByGoal(goalId: Long): Flow<List<SavingTransactionEntity>> =
        savingTxDao.observeByGoal(goalId)

    suspend fun createSavingGoal(
        userId: Long,
        name: String,
        targetAmount: Double,
        initialDeposit: Double,
        flowerType: String,
        startDateMillis: Long,
        targetDateMillis: Long
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return@withContext Result.failure(IllegalArgumentException("Vui lòng nhập tên mục tiêu tiết kiệm."))
        if (targetAmount <= 0.0) return@withContext Result.failure(IllegalArgumentException("Số tiền mục tiêu phải lớn hơn 0."))
        if (initialDeposit < 0.0) return@withContext Result.failure(IllegalArgumentException("Số tiền ban đầu không được âm."))
        if (targetDateMillis < startDateMillis) return@withContext Result.failure(IllegalArgumentException("Ngày hoàn thành phải sau hoặc bằng ngày bắt đầu."))

        val available = getAvailableBalanceSync(userId)
        if (initialDeposit > available) {
            return@withContext Result.failure(
                IllegalArgumentException("Số tiền ban đầu vượt quá số dư khả dụng (${FormatUtils.formatMoney(available)}).")
            )
        }

        val goalId = db.withTransaction {
            val completed = initialDeposit >= targetAmount
            val id = savingGoalDao.insert(
                SavingGoalEntity(
                    userId = userId,
                    name = cleanName,
                    targetAmount = targetAmount,
                    currentSavedAmount = initialDeposit,
                    flowerType = flowerType,
                    startDateMillis = startDateMillis,
                    targetDateMillis = targetDateMillis,
                    isCompleted = completed,
                    completedAtMillis = if (completed) System.currentTimeMillis() else null
                )
            )
            if (initialDeposit > 0.0) {
                savingTxDao.insert(
                    SavingTransactionEntity(
                        userId = userId,
                        goalId = id,
                        type = SavingTxType.DEPOSIT,
                        amount = initialDeposit,
                        dateMillis = startDateMillis,
                        note = "Số tiền tiết kiệm ban đầu"
                    )
                )
            }
            evaluateAchievementsInternal(userId)
            id
        }
        Result.success(goalId)
    }

    suspend fun updateSavingGoal(
        goalId: Long,
        name: String,
        targetAmount: Double,
        targetDateMillis: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (name.trim().isEmpty()) return@withContext Result.failure(IllegalArgumentException("Tên mục tiêu không được để trống."))
        if (targetAmount <= 0.0) return@withContext Result.failure(IllegalArgumentException("Số tiền mục tiêu phải lớn hơn 0."))

        db.withTransaction {
            val goal = savingGoalDao.getByIdSync(goalId)
                ?: throw IllegalStateException("Không tìm thấy mục tiêu tiết kiệm.")
            val completed = goal.currentSavedAmount >= targetAmount
            savingGoalDao.update(
                goal.copy(
                    name = name.trim(),
                    targetAmount = targetAmount,
                    targetDateMillis = targetDateMillis,
                    isCompleted = completed,
                    completedAtMillis = if (completed) (goal.completedAtMillis ?: System.currentTimeMillis()) else null
                )
            )
            evaluateAchievementsInternal(goal.userId)
        }
        Result.success(Unit)
    }

    /**
     * Gửi tiền vào mục tiêu tiết kiệm (Chuyển khoản nội bộ):
     * - Trừ số dư khả dụng (thông qua tổng DEPOSIT trong saving_transactions)
     * - Cộng vào currentSavedAmount của mục tiêu
     * - KHÔNG tạo transaction chi tiêu
     * Trả về Boolean: true nếu giao dịch này vừa đưa mục tiêu lên 100% hoàn thành!
     */
    suspend fun depositToSavingGoal(
        userId: Long,
        goalId: Long,
        amount: Double,
        dateMillis: Long,
        note: String
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Số tiền gửi phải lớn hơn 0."))
        }
        val available = getAvailableBalanceSync(userId)
        if (amount > available) {
            return@withContext Result.failure(
                IllegalArgumentException("Số tiền gửi (${FormatUtils.formatMoney(amount)}) vượt quá số dư khả dụng (${FormatUtils.formatMoney(available)}).")
            )
        }

        val justCompleted = db.withTransaction {
            val goal = savingGoalDao.getByIdSync(goalId)
                ?: throw IllegalStateException("Không tìm thấy mục tiêu tiết kiệm.")
            val wasCompleted = goal.isCompleted
            val newSaved = goal.currentSavedAmount + amount
            val nowCompleted = newSaved >= goal.targetAmount

            savingGoalDao.update(
                goal.copy(
                    currentSavedAmount = newSaved,
                    isCompleted = nowCompleted,
                    completedAtMillis = if (nowCompleted) (goal.completedAtMillis ?: System.currentTimeMillis()) else null
                )
            )
            savingTxDao.insert(
                SavingTransactionEntity(
                    userId = userId,
                    goalId = goalId,
                    type = SavingTxType.DEPOSIT,
                    amount = amount,
                    dateMillis = dateMillis,
                    note = note.trim().ifEmpty { "Gửi tiền vào ${goal.name}" }
                )
            )
            evaluateAchievementsInternal(userId)
            !wasCompleted && nowCompleted
        }
        Result.success(justCompleted)
    }

    /**
     * Rút tiền từ mục tiêu tiết kiệm (Chuyển khoản nội bộ):
     * - Trừ currentSavedAmount của mục tiêu
     * - Cộng lại vào số dư khả dụng (thông qua tổng WITHDRAW trong saving_transactions)
     * - KHÔNG tạo transaction thu nhập
     * - Tự động tính lại giai đoạn phát triển cây/hoa và trạng thái hoàn thành
     */
    suspend fun withdrawFromSavingGoal(
        userId: Long,
        goalId: Long,
        amount: Double,
        dateMillis: Long,
        note: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (amount <= 0.0) {
            return@withContext Result.failure(IllegalArgumentException("Số tiền rút phải lớn hơn 0."))
        }
        val goal = savingGoalDao.getByIdSync(goalId)
            ?: return@withContext Result.failure(IllegalStateException("Không tìm thấy mục tiêu tiết kiệm."))

        if (amount > goal.currentSavedAmount) {
            return@withContext Result.failure(
                IllegalArgumentException("Số tiền rút (${FormatUtils.formatMoney(amount)}) vượt quá số tiền đã tiết kiệm (${FormatUtils.formatMoney(goal.currentSavedAmount)}).")
            )
        }

        db.withTransaction {
            val newSaved = (goal.currentSavedAmount - amount).coerceAtLeast(0.0)
            val stillCompleted = newSaved >= goal.targetAmount
            savingGoalDao.update(
                goal.copy(
                    currentSavedAmount = newSaved,
                    isCompleted = stillCompleted,
                    completedAtMillis = if (stillCompleted) goal.completedAtMillis else null
                )
            )
            savingTxDao.insert(
                SavingTransactionEntity(
                    userId = userId,
                    goalId = goalId,
                    type = SavingTxType.WITHDRAW,
                    amount = amount,
                    dateMillis = dateMillis,
                    note = note.trim().ifEmpty { "Rút tiền từ ${goal.name}" }
                )
            )
            evaluateAchievementsInternal(userId)
        }
        Result.success(Unit)
    }

    suspend fun deleteSavingGoal(goalId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        db.withTransaction {
            val goal = savingGoalDao.getByIdSync(goalId) ?: return@withTransaction
            // Because saving_transactions CASCADE deletes with saving_goals, deleting the goal automatically
            // removes its deposit/withdraw rows, which restores the exact net saved amount back to availableBalance!
            savingGoalDao.delete(goal)
        }
        Result.success(Unit)
    }

    // ==================== ACHIEVEMENTS ====================

    fun observeAchievements(userId: Long): Flow<List<AchievementEntity>> = achievementDao.observeAll(userId)

    private suspend fun evaluateAchievementsInternal(userId: Long) {
        val existing = achievementDao.getAllSync(userId)
        if (existing.isEmpty()) {
            seedDefaultAchievements(userId)
        }
        val all = achievementDao.getAllSync(userId)
        val goals = savingGoalDao.getAllSync(userId)
        val savingTxs = savingTxDao.getAllSync(userId)
        val txs = transactionDao.getAllSync(userId)
        val totalSaved = goals.sumOf { it.currentSavedAmount }
        val now = System.currentTimeMillis()

        val conditions = mapOf(
            "FIRST_SEED" to (goals.isNotEmpty()),
            "FIRST_DEPOSIT" to (savingTxs.any { it.type == SavingTxType.DEPOSIT }),
            "FIRST_BLOOM" to (goals.any { it.isCompleted || it.progressPercent() >= 100.0 }),
            "SAVER_5M" to (totalSaved >= 5_000_000.0),
            "GARDEN_3" to (goals.size >= 3),
            "TX_5" to (txs.size >= 5)
        )

        for (ach in all) {
            val met = conditions[ach.code] == true
            if (met && !ach.isUnlocked) {
                achievementDao.update(ach.copy(isUnlocked = true, unlockedAtMillis = now))
            }
        }
    }

    // ==================== SETTINGS ====================

    fun observeSettings(userId: Long): Flow<AppSettingsEntity?> = settingsDao.observe(userId)

    suspend fun getSettingsSync(userId: Long): AppSettingsEntity = withContext(Dispatchers.IO) {
        settingsDao.getSync(userId) ?: AppSettingsEntity(userId = userId)
    }

    suspend fun saveSettings(settings: AppSettingsEntity) = withContext(Dispatchers.IO) {
        settingsDao.upsert(settings)
    }

    // ==================== LOCAL BACKUP & RESTORE ====================

    private fun backupFileForUser(userId: Long): File {
        val dir = File(context.filesDir, "backups")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "moneymate_backup_user_$userId.json")
    }

    fun hasLocalBackup(userId: Long): Boolean = backupFileForUser(userId).exists()

    suspend fun exportBackupLocal(userId: Long): BackupOperationResult = withContext(Dispatchers.IO) {
        try {
            val user = userDao.getById(userId)
                ?: return@withContext BackupOperationResult(false, false, "Sao lưu thất bại", "Không tìm thấy dữ liệu tài khoản.", "")
            val settings = settingsDao.getSync(userId)
            val categories = categoryDao.getAllSync(userId)
            val transactions = transactionDao.getAllSync(userId)
            val budgets = budgetDao.getAllSync(userId)
            val goals = savingGoalDao.getAllSync(userId)
            val savingTxs = savingTxDao.getAllSync(userId)
            val achievements = achievementDao.getAllSync(userId)

            val now = System.currentTimeMillis()
            val payload = BackupPayload(
                exportedAtMillis = now,
                user = user,
                settings = settings,
                categories = categories,
                transactions = transactions,
                budgets = budgets,
                savingGoals = goals,
                savingTransactions = savingTxs,
                achievements = achievements
            )
            val json = gson.toJson(payload)
            backupFileForUser(userId).writeText(json, Charsets.UTF_8)

            val summary = "${transactions.size} giao dịch • ${categories.size} danh mục • ${budgets.size} ngân sách • ${goals.size} mục tiêu tiết kiệm"
            val updatedSettings = (settings ?: AppSettingsEntity(userId = userId)).copy(
                lastBackupAtMillis = now,
                lastBackupSummary = summary
            )
            settingsDao.upsert(updatedSettings)

            BackupOperationResult(
                success = true,
                isRestore = false,
                title = "Sao lưu thành công!",
                message = "Toàn bộ dữ liệu Money Mate đã được sao lưu cục bộ an toàn trên thiết bị.",
                summary = summary,
                timestampMillis = now
            )
        } catch (e: Exception) {
            BackupOperationResult(
                success = false,
                isRestore = false,
                title = "Chưa thể sao lưu",
                message = "Đã xảy ra lỗi khi tạo bản sao lưu: ${e.message ?: "Lỗi không xác định"}",
                summary = ""
            )
        }
    }

    suspend fun restoreBackupLocal(userId: Long): BackupOperationResult = withContext(Dispatchers.IO) {
        try {
            val file = backupFileForUser(userId)
            if (!file.exists()) {
                return@withContext BackupOperationResult(
                    success = false,
                    isRestore = true,
                    title = "Chưa thể khôi phục",
                    message = "Không tìm thấy tệp sao lưu cục bộ nào trên thiết bị. Hãy thực hiện sao lưu trước khi khôi phục.",
                    summary = ""
                )
            }
            val json = file.readText(Charsets.UTF_8)
            val payload = gson.fromJson(json, BackupPayload::class.java)
                ?: return@withContext BackupOperationResult(
                    success = false,
                    isRestore = true,
                    title = "Chưa thể khôi phục",
                    message = "Tệp sao lưu không hợp lệ hoặc bị hỏng dữ liệu.",
                    summary = ""
                )

            db.withTransaction {
                val currentUser = userDao.getById(userId)
                    ?: throw IllegalStateException("Tài khoản hiện tại không tồn tại.")

                // Update user's balance & name from backup while preserving current userId
                userDao.update(
                    currentUser.copy(
                        fullName = payload.user.fullName,
                        initialBalance = payload.user.initialBalance,
                        isSetupCompleted = payload.user.isSetupCompleted
                    )
                )

                // Clear current user tables in FK-safe order
                savingTxDao.deleteAllForUser(userId)
                savingGoalDao.deleteAllForUser(userId)
                budgetDao.deleteAllForUser(userId)
                transactionDao.deleteAllForUser(userId)
                categoryDao.deleteAllForUser(userId)
                achievementDao.deleteAllForUser(userId)

                // Re-insert categories preserving old->new ID mapping
                val categoryIdMap = mutableMapOf<Long, Long>()
                for (cat in payload.categories) {
                    val newId = categoryDao.insert(cat.copy(id = 0, userId = userId))
                    categoryIdMap[cat.id] = newId
                }

                // Re-insert transactions
                val restoredTxs = payload.transactions.mapNotNull { tx ->
                    val mappedCatId = categoryIdMap[tx.categoryId] ?: return@mapNotNull null
                    tx.copy(id = 0, userId = userId, categoryId = mappedCatId)
                }
                transactionDao.insertAll(restoredTxs)

                // Re-insert budgets
                val restoredBudgets = payload.budgets.mapNotNull { b ->
                    val mappedCatId = if (b.categoryId == null) null else (categoryIdMap[b.categoryId] ?: return@mapNotNull null)
                    b.copy(id = 0, userId = userId, categoryId = mappedCatId)
                }
                budgetDao.insertAll(restoredBudgets)

                // Re-insert saving goals preserving ID mapping
                val goalIdMap = mutableMapOf<Long, Long>()
                for (g in payload.savingGoals) {
                    val newId = savingGoalDao.insert(g.copy(id = 0, userId = userId))
                    goalIdMap[g.id] = newId
                }

                // Re-insert saving transactions
                val restoredSavingTxs = payload.savingTransactions.mapNotNull { st ->
                    val mappedGoalId = goalIdMap[st.goalId] ?: return@mapNotNull null
                    st.copy(id = 0, userId = userId, goalId = mappedGoalId)
                }
                savingTxDao.insertAll(restoredSavingTxs)

                // Re-insert achievements
                val restoredAchievements = payload.achievements.map { it.copy(id = 0, userId = userId) }
                if (restoredAchievements.isNotEmpty()) {
                    achievementDao.insertAll(restoredAchievements)
                } else {
                    seedDefaultAchievements(userId)
                }

                payload.settings?.let {
                    settingsDao.upsert(it.copy(userId = userId))
                }
            }

            val summary = "Đã khôi phục ${payload.transactions.size} giao dịch • ${payload.categories.size} danh mục • ${payload.budgets.size} ngân sách • ${payload.savingGoals.size} mục tiêu tiết kiệm"
            BackupOperationResult(
                success = true,
                isRestore = true,
                title = "Khôi phục thành công!",
                message = "Dữ liệu Money Mate của bạn đã được khôi phục từ bản sao lưu ngày ${FormatUtils.formatDateTime(payload.exportedAtMillis)}.",
                summary = summary,
                timestampMillis = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            BackupOperationResult(
                success = false,
                isRestore = true,
                title = "Chưa thể khôi phục",
                message = "Không thể khôi phục dữ liệu: ${e.message ?: "Lỗi định dạng tệp"}",
                summary = ""
            )
        }
    }
}
