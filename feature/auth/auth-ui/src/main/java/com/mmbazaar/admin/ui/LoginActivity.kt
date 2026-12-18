package com.mmbazaar.admin.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.util.Log
import androidx.appcompat.app.AlertDialog
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.mmbazaar.admin.ui.auth.AuthViewModel
import com.mmbazaar.admin.feature.auth.ui.databinding.ActivityLoginBinding
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        showPreviousCrashReport()

        // Read the encrypted session off the main thread; Android Keystore work
        // should never delay the first frame on low-memory devices.
        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = "সেশন যাচাই হচ্ছে..."
        lifecycleScope.launch {
            val hasSession = runCatching { authViewModel.hasExistingSession() }.getOrDefault(false)
            if (isFinishing || isDestroyed) return@launch
            if (hasSession) {
                val bioMgr = BiometricManager.from(this@LoginActivity)
                val canBio = bioMgr.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                    BiometricManager.BIOMETRIC_SUCCESS
                if (canBio) {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "লগইন করুন"
                    binding.btnBiometric.visibility = View.VISIBLE
                    binding.btnBiometric.setOnClickListener { promptBiometric() }
                    promptBiometric()
                } else {
                    verifyExistingSession()
                }
            } else {
                binding.btnLogin.isEnabled = true
                binding.btnLogin.text = "লগইন করুন"
            }
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim().orEmpty()
            val pass = binding.etPassword.text?.toString().orEmpty()
            if (email.isEmpty() || pass.isEmpty()) {
                AdminUtils.showFeedback(binding.root, "ইমেইল ও পাসওয়ার্ড দিন", true)
                return@setOnClickListener
            }
            binding.btnLogin.isEnabled = false
            binding.btnLogin.text = "⏳ অপেক্ষা করুন..."
            lifecycleScope.launch {
                Log.i("MMAdminStartup", "Login submitted")
                try {
                    authViewModel.verifySessionOrLogin(email, pass)
                        .onSuccess { (name, role) ->
                            Log.i("MMAdminStartup", "Credentials and admin role verified; opening MainActivity")
                            openMain(name, role.key)
                        }
                        .onFailure { error ->
                            Log.e("MMAdminStartup", "Login or account verification failed", error)
                            binding.btnLogin.isEnabled = true
                            binding.btnLogin.text = "লগইন করুন"
                            AdminUtils.showFeedback(binding.root, error.message ?: "লগইন ব্যর্থ", true)
                        }
                } catch (error: Exception) {
                    Log.e("MMAdminStartup", "Unexpected login navigation failure", error)
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "লগইন করুন"
                    AdminUtils.showFeedback(binding.root, "লগইন সম্পন্ন হলেও অ্যাপ খুলতে সমস্যা: ${error.localizedMessage ?: "unknown error"}", true)
                }
            }
        }
    }

    private fun showPreviousCrashReport() {
        val prefs = getSharedPreferences("startup_diagnostics", MODE_PRIVATE)
        val report = prefs.getString("last_crash_report", null) ?: return
        AlertDialog.Builder(this)
            .setTitle("আগের অ্যাপ ক্র্যাশের রিপোর্ট")
            .setMessage(report.take(7000))
            .setPositiveButton("রিপোর্ট কপি করুন") { _, _ ->
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("MM Bazaar crash report", report))
                prefs.edit().remove("last_crash_report").apply()
                AdminUtils.showFeedback(binding.root, "ক্র্যাশ রিপোর্ট কপি হয়েছে")
            }
            .setNegativeButton("বন্ধ করুন", null)
            .show()
    }

    private fun promptBiometric() {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                verifyExistingSession()
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("MM BAZAAR Admin আনলক")
            .setSubtitle("আপনার ফিঙ্গারপ্রিন্ট ব্যবহার করে প্রবেশ করুন")
            .setNegativeButtonText("পাসওয়ার্ড ব্যবহার করুন")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }

    private fun verifyExistingSession() {
        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = "সেশন যাচাই হচ্ছে..."
        lifecycleScope.launch {
            authViewModel.verifySessionOrLogin(null, null)
                .onSuccess { (name, role) -> openMain(name, role.key) }
                .onFailure {
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = "লগইন করুন"
                    binding.btnBiometric.visibility = View.GONE
                }
        }
    }

    private fun openMain(name: String, roleKey: String) {
        startActivity(Intent().setClassName(packageName, "com.mmbazaar.admin.ui.MainActivity").apply {
            putExtra("ADMIN_NAME", name)
            putExtra("ADMIN_ROLE", roleKey)
        })
        finish()
    }
}
