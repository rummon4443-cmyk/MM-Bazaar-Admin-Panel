package com.mmbazaar.admin.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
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

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, DashboardFragment())
                .commit()
        }

        // Bottom navigation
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
        val density = resources.displayMetrics.density
        val cornerRadiusPx = 18f * density
        val centerBumpHeightPx = 8f * density
        val centerBumpHalfWidthPx = 42f * density

        val navDrawable = CurvedBottomNavDrawable(
            fillColor = getColor(R.color.palette_navy),
            cornerRadiusPx = cornerRadiusPx,
            centerBumpHeightPx = centerBumpHeightPx,
            centerBumpHalfWidthPx = centerBumpHalfWidthPx
        )
        binding.bottomNav.background = navDrawable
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
        val night = androidx.appcompat.app.AppCompatDelegate.getDefaultNightMode() ==
                androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
            if (night) androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO
            else androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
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
```[span_3](start_span)[span_3](end_span)[span_4](start_span)[span_4](end_span)[span_5](start_span)[span_5](end_span)

আপনি এটি রান করে দেখুন—চিকন (`52dp`), দুই পাশে রাউন্ডেড এবং মাঝখানে উঁচু কার্ভড শেপটি কেমন দেখায় জানাবেন; কোনো জায়গায় কার্ভ বা রাউন্ড সামান্য কমবেশি করতে হলে বলে দেবেন।
