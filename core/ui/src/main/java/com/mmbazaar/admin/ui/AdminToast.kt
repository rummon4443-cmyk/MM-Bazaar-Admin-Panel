package com.mmbazaar.admin.ui

import android.graphics.Color
import android.view.View
import com.google.android.material.snackbar.Snackbar

/** Consistent, accessible success/error feedback for feature-owned screens. */
object AdminToast {
    fun show(anchor: View, message: CharSequence, isError: Boolean = false) {
        if (message.isBlank()) return
        Snackbar.make(anchor, message, Snackbar.LENGTH_SHORT).apply {
            setBackgroundTint(
                if (isError) Color.rgb(166, 48, 48) else Color.rgb(34, 105, 78)
            )
            setTextColor(Color.WHITE)
            setActionTextColor(Color.WHITE)
            animationMode = Snackbar.ANIMATION_MODE_SLIDE
        }.show()
    }
}
