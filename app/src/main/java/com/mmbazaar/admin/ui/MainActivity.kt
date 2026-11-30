package com.mmbazaar.admin.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.mmbazaar.admin.R
import com.mmbazaar.admin.data.model.AdminRole
import com.mmbazaar.admin.databinding.ActivityMainBinding
import com.mmbazaar.admin.ui.dashboard.DashboardFragment
import com.mmbazaar.admin.ui.orders.OrdersFragment
import com.mmbazaar.admin.ui.products.ProductsFragment
import com.mmbazaar.admin.ui.sections.ManagementListFragment
import com.mmbazaar.admin.ui.sections.SectionsFragment
import com.mmbazaar.admin.ui.sections.SettingsFragment
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: AdminViewModel by viewModels()
    private var lastBackTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupBottomNavCurvedShape()

        viewModel.adminName.value = intent.getStringExtra("ADMIN_NAME") ?: "Super Admin"
        val role = AdminRole.from(intent.getStringExtra("ADMIN_ROLE") ?: "admin")
        viewModel.adminRole.value = role
        viewModel.startAllSync()

        // Bottom navigation. The center floating capsule selects the Dashboard item.
        binding.bottomNav.setOnItemSelectedListener { item ->
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            val frag = when (item.itemId) {
                R.id.nav_dash -> DashboardFragment()
                R.id.nav_orders -> OrdersFragment()
                R.id.nav_products -> ProductsFragment.newInstance(false)
                R.id.nav_sections -> SectionsFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> return@setOnItemSelectedListener false
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, frag)
                .commit()
            true
        }
        binding.navDashboardButton.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_dash
        }
        // Always open on Dashboard when the activity is created.
        binding.bottomNav.selectedItemId = R.id.nav_dash

        // Global toast/snackbar
        lifecycleScope.launch {
            viewModel.toastEvent.collect { (msg, isErr) ->
                val sb = Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT)
                if (isErr) sb.setBackgroundTint(getColor(R.color.status_danger))
                sb.show()
            }
        }

        // Back press
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else if (binding.bottomNav.selectedItemId != R.id.nav_dash) {
                    binding.bottomNav.selectedItemId = R.id.nav_dash
                } else {
                    val now = System.currentTimeMillis()
                    if (now - lastBackTime < 2000) finish()
                    else {
                        lastBackTime = now
                        Toast.makeText(
                            this@MainActivity,
                            "বের হতে আবার ব্যাক চাপুন",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        })
    }

    private fun setupBottomNavCurvedShape() {
        binding.bottomNav.setItemActiveIndicatorEnabled(false)
        val density = resources.displayMetrics.density
        val cornerRadiusPx = 20f * density
        val centerBumpHeightPx = 20f * density
        val centerBumpHalfWidthPx = 58f * density

        val navDrawable = CurvedBottomNavDrawable(
            fillColor = getColor(R.color.palette_navy),
            cornerRadiusPx = cornerRadiusPx,
            centerBumpHeightPx = centerBumpHeightPx,
            centerBumpHalfWidthPx = centerBumpHalfWidthPx,
            borderColor = getColor(R.color.palette_gold),
            borderWidthPx = 1.2f * density
        )
        binding.bottomNav.background = navDrawable

        binding.bottomNav.post {
            for (i in 0 until binding.bottomNav.childCount) {
                val child: View = binding.bottomNav.getChildAt(i)
                if (child is ViewGroup) {
                    child.clipChildren = false
                    child.clipToPadding = false
                }
                child.translationY = 0f
            }
        }
    }

    // Called from DashboardFragment header buttons
    fun openMessages() {
        if (viewModel.isSectionAllowed("chats")) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ManagementListFragment.newInstance("chats"))
                .addToBackStack("messages")
                .commit()
        }
    }

    fun toggleTheme() {
        val night = AppCompatDelegate.getDefaultNightMode() ==
                AppCompatDelegate.MODE_NIGHT_YES
        AppCompatDelegate.setDefaultNightMode(
            if (night) AppCompatDelegate.MODE_NIGHT_NO
            else AppCompatDelegate.MODE_NIGHT_YES
        )
    }

    fun doLogout() {
        lifecycleScope.launch {
            viewModel.client.signOut()
            startActivity(Intent(this@MainActivity, LoginActivity::class.java))
            finish()
        }
    }
}
