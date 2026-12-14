package com.mmbazaar.admin.ui.supplier

import android.app.AlertDialog
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

internal fun SupplierListFragment.confirmDestructive(
    title: String,
    message: String,
    danger: Boolean = true,
    onConfirm: () -> Unit
) {
    val dialog = AlertDialog.Builder(requireContext())
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton("বাতিল", null)
        .setPositiveButton("নিশ্চিত করুন") { _, _ -> onConfirm() }
        .create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
            if (danger) android.graphics.Color.rgb(190, 55, 55)
            else android.graphics.Color.rgb(23, 107, 80)
        )
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(
            android.graphics.Color.rgb(100, 116, 139)
        )
    }
    dialog.show()
}

internal fun SupplierListFragment.formContainer(): LinearLayout =
    LinearLayout(requireContext()).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(10), dp(18), dp(18))
        clipToPadding = false
    }

internal fun SupplierListFragment.formScroll(content: View): ScrollView =
    ScrollView(requireContext()).apply {
        isFillViewport = true
        addView(content)
    }

internal fun SupplierListFragment.showValidatedForm(
    builder: AlertDialog.Builder,
    validate: () -> String?,
    onSave: () -> Unit
) {
    val dialog = builder
        .setPositiveButton("সেভ", null)
        .setNegativeButton("বাতিল", null)
        .create()
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val error = validate()
            if (error != null) viewModel.showMsg(error, true)
            else {
                dialog.dismiss()
                onSave()
            }
        }
    }
    dialog.show()
    dialog.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    dialog.window?.setLayout(
        minOf(resources.displayMetrics.widthPixels - dp(28), dp(560)),
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    )
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.rgb(23, 107, 80))
    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.rgb(100, 116, 139))
}
