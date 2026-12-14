package com.nhom14.moneymate

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.nhom14.moneymate.databinding.ActivityMainBinding
import com.nhom14.moneymate.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private val viewModel: MainViewModel by viewModels()

    private val topLevelDestinations = setOf(
        R.id.homeFragment,
        R.id.transactionListFragment,
        R.id.addTransactionFragment,
        R.id.treeSavesFragment,
        R.id.statisticsFragment
    )

    private val petVisibleDestinations = setOf(
        R.id.homeFragment,
        R.id.transactionListFragment,
        R.id.treeSavesFragment,
        R.id.statisticsFragment,
        R.id.savingGoalDetailFragment
    )

    private var appliedDarkMode: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHost.navController

        setupBottomNav()
        setupFloatingPet()
        observeGlobalState()

        // Auto-resume logged-in user if rememberMe was enabled
        if (savedInstanceState == null && viewModel.sessionManager.isLoggedIn() && viewModel.sessionManager.rememberMe) {
            lifecycleScope.launch {
                val user = viewModel.repository.getUserSync(viewModel.sessionManager.loggedInUserId)
                if (user != null) {
                    val dest = if (user.isSetupCompleted) R.id.homeFragment else R.id.initialSetupFragment
                    navController.navigate(
                        dest,
                        null,
                        NavOptions.Builder().setPopUpTo(R.id.welcomeFragment, true).build()
                    )
                }
            }
        }
    }

    private fun setupBottomNav() {
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked)
        )
        val colors = intArrayOf(
            getColor(R.color.mm_nav_active),
            getColor(R.color.mm_nav_inactive)
        )
        val colorStateList = ColorStateList(states, colors)
        binding.bottomNavigation.itemIconTintList = colorStateList
        binding.bottomNavigation.itemTextColor = colorStateList

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            if (navController.currentDestination?.id == item.itemId) return@setOnItemSelectedListener true
            if (item.itemId == R.id.addTransactionFragment) {
                navController.navigate(R.id.addTransactionFragment)
                return@setOnItemSelectedListener true
            }
            val options = NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.homeFragment, false)
                .build()
            navController.navigate(item.itemId, null, options)
            true
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val showNav = destination.id in topLevelDestinations && destination.id != R.id.addTransactionFragment
            binding.bottomNavigation.visibility = if (showNav) View.VISIBLE else View.GONE
            if (showNav) {
                binding.bottomNavigation.menu.findItem(destination.id)?.isChecked = true
            }

            val showPet = destination.id in petVisibleDestinations && viewModel.userId.value > 0L
            binding.petFloatingPill.visibility = if (showPet) View.VISIBLE else View.GONE
        }
    }

    private fun setupFloatingPet() {
        binding.petFloatingPill.setOnClickListener {
            viewModel.setFocusedPetCategory(null)
            if (navController.currentDestination?.id != R.id.petStatusFragment) {
                navController.navigate(R.id.petStatusFragment)
            }
        }
    }

    private fun observeGlobalState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.petState.collect { state ->
                        binding.petFloatingMascot.mood = state.mood
                        binding.tvPetFloatingMood.text = "Miu • ${state.mood.shortBadge}"
                        binding.tvPetFloatingMood.setTextColor(Color.parseColor(state.mood.colorHex))
                        binding.tvPetFloatingLevel.text = "Cấp ${state.level}"
                    }
                }
                launch {
                    viewModel.settings.collect { s ->
                        if (s.userId > 0L && appliedDarkMode != s.darkMode) {
                            appliedDarkMode = s.darkMode
                            val mode = if (s.darkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                            if (AppCompatDelegate.getDefaultNightMode() != mode) {
                                AppCompatDelegate.setDefaultNightMode(mode)
                            }
                        }
                    }
                }
            }
        }
    }
}
