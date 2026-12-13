package com.mmbazaar.admin.ui

import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.util.Log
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

        Log.i("MMAdminStartup", "MainActivity onCreate: begin")
        try {
            setupBottomNavCurvedShape()
            viewModel.adminName.value = intent.getStringExtra("ADMIN_NAME") ?: "Super Admin"
            val role = AdminRole.from(intent.getStringExtra("ADMIN_ROLE") ?: "admin")
            viewModel.adminRole.value = role
        } catch (error: Exception) {
            Log.e("MMAdminStartup", "MainActivity view initialization failed", error)
            Toast.makeText(this, "অ্যাপ শুরু করা যায়নি: ${error.localizedMessage ?: "unknown error"}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Bottom navigation. The center floating capsule selects the Dashboard item.
        binding.bottomNav.setOnItemSelectedListener { item ->
            updateCustomNavSelection(item.itemId)
            supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
            val frag = when (item.itemId) {
                R.id.nav_dash -> DashboardFragment()
                R.id.nav_orders -> OrdersFragment()
                R.id.nav_products -> ProductsFragment.newInstance(false)
                R.id.nav_sections -> SectionsFragment()
                R.id.nav_settings -> SettingsFragment()
                else -> return@setOnItemSelectedListener false
            }
            try {
                Log.i("MMAdminStartup", "Opening fragment: ${frag::class.java.simpleName}")
                supportFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, frag)
                    .commitNow()
                Log.i("MMAdminStartup", "Fragment opened: ${frag::class.java.simpleName}")
            } catch (error: Exception) {
                Log.e("MMAdminStartup", "Fragment open failed: ${frag::class.java.simpleName}", error)
                Toast.makeText(
                    this,
                    "পেজ খুলতে সমস্যা হয়েছে: ${error.localizedMessage ?: "unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnItemSelectedListener false
            }
            true
        }
        binding.navDashboardButton.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_dash
        }
        binding.navProductsButton.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_products
        }
        binding.navOrdersButton.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_orders
        }
        binding.navSectionsButton.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_sections
        }
        binding.navSettingsButton.setOnClickListener {
            binding.bottomNav.selectedItemId = R.id.nav_settings
        }
        // Always open on Dashboard when the activity is created.
        updateCustomNavSelection(R.id.nav_dash)
        binding.bottomNav.selectedItemId = R.id.nav_dash
        Log.i("MMAdminStartup", "Initial Dashboard transaction requested")
        viewModel.startAllSync()
        Log.i("MMAdminStartup", "Initial data sync started")

        // Global toast/snackbar
        lifecycleScope.launch {
            viewModel.toastEvent.collect { (msg, isErr) ->
                val snackbar = Snackbar.make(
                    binding.root,
                    if (isErr) "⚠  $msg" else "✓  $msg",
                    if (isErr) Snackbar.LENGTH_LONG else Snackbar.LENGTH_SHORT
                )
                val surfaceColor = getColor(if (isErr) R.color.status_danger else R.color.palette_navy)
                snackbar.view.background = GradientDrawable().apply {
                    setColor(surfaceColor)
                    cornerRadius = 16f * resources.displayMetrics.density
                }
                snackbar.setTextColor(getColor(android.R.color.white))
                snackbar.setAction("বন্ধ") { snackbar.dismiss() }
                snackbar.setActionTextColor(getColor(R.color.palette_gold))
                snackbar.setAnchorView(binding.navSurface)
                snackbar.animationMode = Snackbar.ANIMATION_MODE_SLIDE
                snackbar.show()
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

    private fun updateCustomNavSelection(selectedId: Int) {
        val gold = getColor(R.color.palette_gold)
        val white = android.graphics.Color.WHITE
        binding.navProductsIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == R.id.nav_products) gold else white)
        binding.navProductsLabel.setTextColor(if (selectedId == R.id.nav_products) gold else white)
        binding.navOrdersIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == R.id.nav_orders) gold else white)
        binding.navOrdersLabel.setTextColor(if (selectedId == R.id.nav_orders) gold else white)
        binding.navSectionsIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == R.id.nav_sections) gold else white)
        binding.navSectionsLabel.setTextColor(if (selectedId == R.id.nav_sections) gold else white)
        binding.navSettingsIcon.imageTintList = android.content.res.ColorStateList.valueOf(if (selectedId == R.id.nav_settings) gold else white)
        binding.navSettingsLabel.setTextColor(if (selectedId == R.id.nav_settings) gold else white)
    }

    private fun setupBottomNavCurvedShape() {
        binding.bottomNav.setItemActiveIndicatorEnabled(false)
        val density = resources.displayMetrics.density
        val cornerRadiusPx = 26f * density
        val centerBumpHeightPx = 30f * density
        val centerBumpHalfWidthPx = 58f * density

        val navDrawable = CurvedBottomNavDrawable(
            fillColor = getColor(R.color.palette_navy),
            cornerRadiusPx = cornerRadiusPx,
            centerBumpHeightPx = centerBumpHeightPx,
            centerBumpHalfWidthPx = centerBumpHalfWidthPx,
            borderColor = getColor(R.color.palette_gold),
            borderWidthPx = 1.2f * density
        )
        binding.navSurface.background = navDrawable

        binding.navSurface.post {
            binding.navSurface.clipChildren = false
            binding.navSurface.clipToPadding = false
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


    fun doLogout() {
        lifecycleScope.launch {
            viewModel.client.signOut()
            startActivity(Intent(this@MainActivity, LoginActivity::class.java))
            finish()
        }
    }
}
