package com.mmbazaar.admin.ui.dashboard

import android.content.Context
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
