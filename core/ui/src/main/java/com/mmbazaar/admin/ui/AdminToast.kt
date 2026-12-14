package com.mmbazaar.admin.ui

import android.view.View
import androidx.core.content.ContextCompat
import com.google.android.material.snackbar.Snackbar
import com.mmbazaar.admin.presentation.R

/** Consistent, accessible success/error feedback for feature-owned screens. */
object AdminToast {
    fun show(anchor: View, message: CharSequence, isError: Boolean = false) {
        if (message.isBlank()) return

        Snackbar.make(
            anchor,
            message,
            if (isError) Snackbar.LENGTH_LONG else Snackbar.LENGTH_SHORT
        ).apply {
            setBackgroundTint(
                ContextCompat.getColor(
                    anchor.context,
                    if (isError) R.color.status_danger else R.color.status_success
                )
            )
            setTextColor(ContextCompat.getColor(anchor.context, R.color.palette_ivory))
            setActionTextColor(ContextCompat.getColor(anchor.context, R.color.palette_ivory))
            animationMode = Snackbar.ANIMATION_MODE_SLIDE
        }.show()
    }
}
