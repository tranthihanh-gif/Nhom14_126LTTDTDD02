package com.nhom14.moneymate

import android.app.Application
import com.nhom14.moneymate.data.local.MoneyMateDatabase
import com.nhom14.moneymate.data.repository.MoneyMateRepository
import com.nhom14.moneymate.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MoneyMateApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: MoneyMateDatabase
        private set
    lateinit var repository: MoneyMateRepository
        private set
    lateinit var sessionManager: SessionManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = MoneyMateDatabase.getInstance(this)
        repository = MoneyMateRepository(this, database)
        sessionManager = SessionManager(this)

        // Ensure demo account & sample data exist for instant showcase/testing
        appScope.launch {
            repository.ensureDemoAccountSeeded()
        }
    }
}
