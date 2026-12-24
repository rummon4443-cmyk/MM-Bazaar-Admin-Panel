package com.mmbazaar.admin.ui.ownproducts

import android.widget.ArrayAdapter
import android.widget.Spinner
import com.mmbazaar.admin.core.model.Category

/** Isolated manual category picker. The form consumes a category id, not Spinner internals. */
class ManualCategorySelector(private val spinner: Spinner) {
    private var categories: List<Category> = emptyList()
    fun submit(items: List<Category>, selectedId: String? = null) {
        categories = items.toList()
        spinner.adapter = ArrayAdapter(
            spinner.context, android.R.layout.simple_spinner_item, categories.map { it.name }
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        spinner.dropDownVerticalOffset = (4 * spinner.resources.displayMetrics.density).toInt()
        categories.indexOfFirst { it.id == selectedId }.takeIf { it >= 0 }?.let(spinner::setSelection)
    }
    val selectedCategoryId: String? get() = categories.getOrNull(spinner.selectedItemPosition)?.id
    val hasSelection: Boolean get() = selectedCategoryId != null
    val isEmpty: Boolean get() = categories.isEmpty()
}
