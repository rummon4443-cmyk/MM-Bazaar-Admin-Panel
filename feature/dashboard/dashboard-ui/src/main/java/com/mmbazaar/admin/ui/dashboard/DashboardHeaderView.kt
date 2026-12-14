package com.mmbazaar.admin.ui.dashboard

import android.content.Context
import android.graphics.LinearGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import com.mmbazaar.admin.feature.dashboard.R as DashboardR

/** Dashboard-owned header component isolated behind a ConstraintLayout boundary. */
class DashboardHeaderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : ConstraintLayout(context, attrs, defStyleAttr) {

    init {
        LayoutInflater.from(context).inflate(DashboardR.layout.view_dashboard_header, this, true)
        val brandTitle = findViewById<TextView>(DashboardR.id.tvHeaderBrandTitle)
        brandTitle.post {
            val textWidth = brandTitle.paint.measureText(brandTitle.text.toString()).coerceAtLeast(1f)
            brandTitle.paint.shader = LinearGradient(
                0f, 0f, textWidth, 0f,
                intArrayOf(
                    android.graphics.Color.WHITE,
                    android.graphics.Color.rgb(139, 211, 199),
                    android.graphics.Color.rgb(45, 212, 191),
                    android.graphics.Color.WHITE
                ),
                null,
                Shader.TileMode.CLAMP
            )
            brandTitle.setShadowLayer(10f, 0f, 2f, android.graphics.Color.rgb(15, 118, 110))
            brandTitle.invalidate()
        }
    }

    val headerCard: FrameLayout get() = findViewById(DashboardR.id.headerCard)
    val headerLogoFrame: FrameLayout get() = findViewById(DashboardR.id.headerLogoFrame)
    val tvAdminBadge: TextView get() = findViewById(DashboardR.id.tvAdminBadge)
    val tvWelcomeAdmin: TextView get() = findViewById(DashboardR.id.tvWelcomeAdmin)
    val tvMessagesBadge: TextView get() = findViewById(DashboardR.id.tvMessagesBadge)
    val btnHeaderMessages: ImageButton get() = findViewById(DashboardR.id.btnHeaderMessages)
    val btnHeaderLogout: ImageButton get() = findViewById(DashboardR.id.btnHeaderLogout)
    val viewHeaderGlass: View get() = findViewById(DashboardR.id.viewHeaderGlass)
}
