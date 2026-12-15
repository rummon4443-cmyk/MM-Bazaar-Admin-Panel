
package com.mmbazaar.admin.ui

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.feature.splash.ui.databinding.ActivitySplashBinding
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding

    private val handler = Handler(Looper.getMainLooper())
    private val runningBubbleAnimators = mutableListOf<AnimatorSet>()
    private val runningSpringAnimations = mutableListOf<SpringAnimation>()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Status Bar-এর কমলা রং পরিবর্তন
        WindowCompat.setDecorFitsSystemWindows(window, true)

        window.statusBarColor = ContextCompat.getColor(this, R.color.palette_navy)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.palette_navy)

        // Dark status bar background-এর জন্য light (white) status bar icons
        WindowInsetsControllerCompat(
            window,
            window.decorView
        ).isAppearanceLightStatusBars = false

        // Dark navigation bar background-এর জন্য light (white) navigation bar icons
        WindowInsetsControllerCompat(
            window,
            window.decorView
        ).isAppearanceLightNavigationBars = false

        // Splash Layout
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Animation শুরু
        playAnimations()

        // অপ্রয়োজনীয় অপেক্ষা বাদ: সর্বোচ্চ ৫০০ms-এর মধ্যে Login screen
        handler.postDelayed({
            startActivity(Intent().setClassName(packageName, "com.mmbazaar.admin.ui.LoginActivity"))
            overridePendingTransition(0, 0)
            finish()
        }, 500)
    }

    private fun playAnimations() {

        // শুরুতে View-গুলো Invisible করা
        binding.glassCard.visibility = View.INVISIBLE
        binding.tvAppName.visibility = View.INVISIBLE
        binding.tvAdmin.visibility = View.INVISIBLE
        binding.tvTagline.visibility = View.INVISIBLE

        binding.progressBar.visibility = View.GONE
        binding.tvVersion.visibility = View.GONE

        // বাবলগুলো Visible করা
        binding.bubble1.visibility = View.VISIBLE
        binding.bubble2.visibility = View.VISIBLE
        binding.bubble3.visibility = View.VISIBLE

        // বাবল Animation
        animateBubble(binding.bubble1, 120f, 150f, 3000)
        animateBubble(binding.bubble2, -150f, -100f, 4000)
        animateBubble(binding.bubble3, 80f, 120f, 2500)

        // ১. Glass Card Spring Animation
        handler.postDelayed({

            binding.glassCard.visibility = View.VISIBLE
            binding.glassCard.alpha = 0f
            binding.glassCard.scaleX = 0.5f
            binding.glassCard.scaleY = 0.5f

            // Fade In
            binding.glassCard.animate()
                .alpha(1f)
                .setDuration(220)
                .start()

            // Spring Scale X
            val springX = SpringAnimation(
                binding.glassCard,
                SpringAnimation.SCALE_X,
                1f
            )

            springX.spring.stiffness =
                SpringForce.STIFFNESS_LOW

            springX.spring.dampingRatio =
                SpringForce.DAMPING_RATIO_HIGH_BOUNCY

            runningSpringAnimations.add(springX)
            springX.start()

            // Spring Scale Y
            val springY = SpringAnimation(
                binding.glassCard,
                SpringAnimation.SCALE_Y,
                1f
            )

            springY.spring.stiffness =
                SpringForce.STIFFNESS_LOW

            springY.spring.dampingRatio =
                SpringForce.DAMPING_RATIO_HIGH_BOUNCY

            runningSpringAnimations.add(springY)
            springY.start()

        }, 40)

        // ২. App Name Animation
        handler.postDelayed({

            binding.tvAppName.visibility = View.VISIBLE
            binding.tvAppName.alpha = 0f
            binding.tvAppName.translationY = 50f

            binding.tvAppName.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220)
                .start()

        }, 100)

        // ৩. Admin Panel Animation
        handler.postDelayed({

            binding.tvAdmin.visibility = View.VISIBLE
            binding.tvAdmin.alpha = 0f
            binding.tvAdmin.translationY = 30f

            binding.tvAdmin.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(800)
                .start()

        }, 150)

        // ৪. Tagline Animation
        handler.postDelayed({

            binding.tvTagline.visibility = View.VISIBLE
            binding.tvTagline.alpha = 0f

            binding.tvTagline.animate()
                .alpha(1f)
                .setDuration(800)
                .start()

        }, 200)

        // ৫. Progress Bar এবং Version Animation
        handler.postDelayed({

            binding.progressBar.visibility = View.VISIBLE
            binding.tvVersion.visibility = View.VISIBLE

            binding.tvVersion.alpha = 0f

            binding.tvVersion.animate()
                .alpha(1f)
                .setDuration(800)
                .start()

        }, 250)
    }

    // বাবলগুলোর Smooth Animation
    private fun animateBubble(
        view: View,
        moveX: Float,
        moveY: Float,
        duration: Long
    ) {

        // X Axis Animation
        val animatorX = ObjectAnimator.ofFloat(
            view,
            "translationX",
            0f,
            moveX
        )

        animatorX.duration = duration
        animatorX.repeatCount = ObjectAnimator.INFINITE
        animatorX.repeatMode = ObjectAnimator.REVERSE
        animatorX.interpolator = LinearInterpolator()

        // Y Axis Animation
        val animatorY = ObjectAnimator.ofFloat(
            view,
            "translationY",
            0f,
            moveY
        )

        animatorY.duration = duration
        animatorY.repeatCount = ObjectAnimator.INFINITE
        animatorY.repeatMode = ObjectAnimator.REVERSE
        animatorY.interpolator = LinearInterpolator()

        // Animator Set
        val animatorSet = AnimatorSet()

        animatorSet.playTogether(
            animatorX,
            animatorY
        )

        // Random Delay
        animatorSet.startDelay =
            (0..1000).random().toLong()

        runningBubbleAnimators.add(animatorSet)
        animatorSet.start()
    }

    override fun onDestroy() {
        super.onDestroy()

        // Pending Handler Callback বন্ধ করা
        handler.removeCallbacksAndMessages(null)
        runningBubbleAnimators.forEach { it.cancel() }
        runningBubbleAnimators.clear()
        runningSpringAnimations.forEach { it.cancel() }
        runningSpringAnimations.clear()
        if (::binding.isInitialized) {
            binding.glassCard.animate().cancel()
            binding.tvAppName.animate().cancel()
            binding.tvAdmin.animate().cancel()
            binding.tvTagline.animate().cancel()
            binding.tvVersion.animate().cancel()
        }
    }
}
