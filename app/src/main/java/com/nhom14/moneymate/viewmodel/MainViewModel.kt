package com.nhom14.moneymate.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom14.moneymate.MoneyMateApp
import com.nhom14.moneymate.data.backup.BackupOperationResult
import com.nhom14.moneymate.data.entity.AchievementEntity
import com.nhom14.moneymate.data.entity.AppSettingsEntity
import com.nhom14.moneymate.data.entity.CategoryBudgetStatus
import com.nhom14.moneymate.data.entity.CategoryEntity
import com.nhom14.moneymate.data.entity.FinancialSummary
import com.nhom14.moneymate.data.entity.PetMood
import com.nhom14.moneymate.data.entity.PetState
import com.nhom14.moneymate.data.entity.SavingGoalEntity
import com.nhom14.moneymate.data.entity.SavingTransactionEntity
import com.nhom14.moneymate.data.entity.TransactionEntity
import com.nhom14.moneymate.data.entity.TransactionWithCategory
import com.nhom14.moneymate.data.entity.UserEntity
import com.nhom14.moneymate.utils.FormatUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MoneyMateApp
    val repository = app.repository
    val sessionManager = app.sessionManager

    private val _userId = MutableStateFlow(sessionManager.loggedInUserId)
    val userId: StateFlow<Long> = _userId.asStateFlow()

    private val _selectedMonthYear = MutableStateFlow(FormatUtils.currentMonthYear())
    val selectedMonthYear: StateFlow<Pair<Int, Int>> = _selectedMonthYear.asStateFlow()

    private val _focusedPetCategoryId = MutableStateFlow<Long?>(null)
    val focusedPetCategoryId: StateFlow<Long?> = _focusedPetCategoryId.asStateFlow()

    private val _lastBackupResult = MutableStateFlow<BackupOperationResult?>(null)
    val lastBackupResult: StateFlow<BackupOperationResult?> = _lastBackupResult.asStateFlow()

    val currentUser: StateFlow<UserEntity?> = _userId.flatMapLatest { uid ->
        if (uid > 0L) repository.observeUser(uid) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<AppSettingsEntity> = _userId.flatMapLatest { uid ->
        if (uid > 0L) {
            repository.observeSettings(uid).map { it ?: AppSettingsEntity(userId = uid) }
        } else {
            flowOf(AppSettingsEntity(userId = -1L))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity(userId = -1L))

    val currencyCode: String
        get() = settings.value.currencyCode

    val financialSummary: StateFlow<FinancialSummary> = combine(_userId, _selectedMonthYear) { uid, my ->
        Pair(uid, my)
    }.flatMapLatest { (uid, my) ->
        if (uid > 0L) repository.observeFinancialSummary(uid, my.first, my.second)
        else flowOf(FinancialSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        FinancialSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
    )

    val transactions: StateFlow<List<TransactionWithCategory>> = _userId.flatMapLatest { uid ->
        if (uid > 0L) repository.observeTransactions(uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> = _userId.flatMapLatest { uid ->
        if (uid > 0L) repository.observeCategories(uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgetStatuses: StateFlow<List<CategoryBudgetStatus>> = combine(_userId, _selectedMonthYear) { uid, my ->
        Pair(uid, my)
    }.flatMapLatest { (uid, my) ->
        if (uid > 0L) repository.observeBudgetStatuses(uid, my.first, my.second) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val petState: StateFlow<PetState> = combine(_userId, _selectedMonthYear, _focusedPetCategoryId) { uid, my, catId ->
        Triple(uid, my, catId)
    }.flatMapLatest { (uid, my, catId) ->
        if (uid > 0L) repository.observePetState(uid, my.first, my.second, catId)
        else flowOf(PetState(PetMood.NORMAL, 1, "Xin chào!", "Hãy đăng nhập để gặp Miu nhé.", 0.0, null, emptyList()))
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        PetState(PetMood.NORMAL, 1, "Miu sẵn sàng!", "Đang tải trạng thái ngân sách...", 0.0, null, emptyList())
    )

    val savingGoals: StateFlow<List<SavingGoalEntity>> = _userId.flatMapLatest { uid ->
        if (uid > 0L) repository.observeSavingGoals(uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = _userId.flatMapLatest { uid ->
        if (uid > 0L) repository.observeAchievements(uid) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setLoggedInUser(userId: Long, remember: Boolean = true) {
        sessionManager.saveSession(userId, remember)
        _userId.value = userId
        _selectedMonthYear.value = FormatUtils.currentMonthYear()
        _focusedPetCategoryId.value = null
    }

    fun logout() {
        sessionManager.clearSession()
        _userId.value = -1L
        _focusedPetCategoryId.value = null
    }

    fun shiftMonth(delta: Int) {
        val (m, y) = _selectedMonthYear.value
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.YEAR, y)
            set(java.util.Calendar.MONTH, m - 1)
            add(java.util.Calendar.MONTH, delta)
        }
        _selectedMonthYear.value = Pair(cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.YEAR))
    }

    fun setMonthYear(month: Int, year: Int) {
        _selectedMonthYear.value = Pair(month, year)
    }

    fun setFocusedPetCategory(categoryId: Long?) {
        _focusedPetCategoryId.value = categoryId
    }

    fun observeTransaction(id: Long): Flow<TransactionWithCategory?> = repository.observeTransactionById(id)

    fun observeSavingGoal(id: Long): Flow<SavingGoalEntity?> = repository.observeSavingGoalById(id)

    fun observeSavingTransactions(goalId: Long): Flow<List<SavingTransactionEntity>> =
        repository.observeSavingTransactionsByGoal(goalId)

    fun setLastBackupResult(result: BackupOperationResult) {
        _lastBackupResult.value = result
    }

    suspend fun login(identifier: String, password: String, remember: Boolean): Result<UserEntity> {
        repository.ensureDemoAccountSeeded()
        val res = repository.login(identifier, password)
        res.onSuccess { user -> setLoggedInUser(user.id, remember) }
        return res
    }

    suspend fun register(fullName: String, email: String, username: String, password: String): Result<UserEntity> {
        val res = repository.register(fullName, email, username, password)
        res.onSuccess { user -> setLoggedInUser(user.id, true) }
        return res
    }

    suspend fun completeInitialSetup(currency: String, initialBalance: Double, selectedExpenseNames: Set<String>): Result<Unit> {
        val uid = _userId.value
        if (uid <= 0L) return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.completeInitialSetup(uid, currency, initialBalance, selectedExpenseNames)
    }

    suspend fun addTransaction(categoryId: Long, type: String, amount: Double, dateMillis: Long, note: String): Result<Pair<Long, CategoryBudgetStatus?>> {
        val uid = _userId.value
        if (uid <= 0L) return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.addTransaction(uid, categoryId, type, amount, dateMillis, note)
    }

    suspend fun updateTransaction(tx: TransactionEntity): Result<CategoryBudgetStatus?> =
        repository.updateTransaction(tx)

    suspend fun deleteTransaction(id: Long): Result<Unit> = repository.deleteTransaction(id)

    suspend fun saveCategory(category: CategoryEntity): Result<Long> = repository.saveCategory(category)

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> = repository.deleteCategory(category)

    suspend fun saveBudgetsForCurrentMonth(totalLimit: Double, categoryLimits: Map<Long, Double>): Result<Unit> {
        val uid = _userId.value
        val (m, y) = _selectedMonthYear.value
        return repository.saveBudgetsForMonth(uid, m, y, totalLimit, categoryLimits)
    }

    suspend fun createSavingGoal(
        name: String,
        targetAmount: Double,
        initialDeposit: Double,
        flowerType: String,
        startDateMillis: Long,
        targetDateMillis: Long
    ): Result<Long> {
        val uid = _userId.value
        if (uid <= 0L) return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.createSavingGoal(uid, name, targetAmount, initialDeposit, flowerType, startDateMillis, targetDateMillis)
    }

    suspend fun updateSavingGoal(goalId: Long, name: String, targetAmount: Double, targetDateMillis: Long): Result<Unit> =
        repository.updateSavingGoal(goalId, name, targetAmount, targetDateMillis)

    suspend fun depositToGoal(goalId: Long, amount: Double, dateMillis: Long, note: String): Result<Boolean> {
        val uid = _userId.value
        if (uid <= 0L) return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.depositToSavingGoal(uid, goalId, amount, dateMillis, note)
    }

    suspend fun withdrawFromGoal(goalId: Long, amount: Double, dateMillis: Long, note: String): Result<Unit> {
        val uid = _userId.value
        if (uid <= 0L) return Result.failure(IllegalStateException("Chưa đăng nhập."))
        return repository.withdrawFromSavingGoal(uid, goalId, amount, dateMillis, note)
    }

    suspend fun deleteSavingGoal(goalId: Long): Result<Unit> = repository.deleteSavingGoal(goalId)

    suspend fun saveSettings(updated: AppSettingsEntity) = repository.saveSettings(updated)

    suspend fun updateUserFullName(newName: String): Result<Unit> = repository.updateUserFullName(_userId.value, newName)

    suspend fun exportBackup(): BackupOperationResult {
        val res = repository.exportBackupLocal(_userId.value)
        _lastBackupResult.value = res
        return res
    }

    suspend fun restoreBackup(): BackupOperationResult {
        val res = repository.restoreBackupLocal(_userId.value)
        _lastBackupResult.value = res
        return res
    }
}
