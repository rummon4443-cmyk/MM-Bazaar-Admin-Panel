package com.mmbazaar.admin.ui.settings

import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.mmbazaar.admin.presentation.R
import com.mmbazaar.admin.data.model.*
import com.mmbazaar.admin.util.AdminUtils
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale

/**
 * Local-first actions for the Settings Control Center.
 * Actions that need a new server contract are deliberately presented as unavailable,
 * rather than pretending a decorative card is a working feature.
 */
data class SettingsControlCenterData(
    val settings: GlobalSettings,
    val dashboardStats: DashboardStats,
    val products: List<Product>,
    val orders: List<Order>,
    val users: List<AppUser>,
    val categories: List<Category>,
    val logs: List<ActivityLog>,
    val isRefreshing: Boolean
)

/**
 * Presentation helper consumes a point-in-time read model and explicit write action.
 * It does not own or reach into application-wide ViewModels/repositories.
 */
class SettingsControlCenter(
    private val fragment: Fragment,
    private val data: () -> SettingsControlCenterData,
    private val saveSettings: (GlobalSettings) -> Unit,
    private val scrollTo: (String) -> Unit
) {
    private val state get() = data()
    private val context get() = fragment.requireContext()
    private val prefs get() = context.getSharedPreferences("settings_local_prefs", 0)
    private val money = { value: Double -> "৳" + String.format(Locale.US, "%,.2f", value) }

    fun bind(root: View) {
        bindClick(root, R.id.featureStoreHours) { storeHours() }
        bindClick(root, R.id.featureDeliveryCalculator) { deliveryCalculator() }
        bindClick(root, R.id.featureDeliveryZones) { deliveryZones() }
        bindClick(root, R.id.featureAnnouncements) { scrollTo("store") }
        bindClick(root, R.id.featureNotifications) { notificationPreferences() }
        bindClick(root, R.id.featureCheckout) { info("Checkout কাস্টমাইজ", "বর্তমান Checkout টগলস Sections → Feature Toggles-এ আছে। নতুন checkout field যোগ করতে ওয়েব ও backend schema একসাথে পরিবর্তন করতে হবে।") }
        bindClick(root, R.id.featureSales) { salesIntelligence() }
        bindClick(root, R.id.featureLowStock) { lowStock() }
        bindClick(root, R.id.featureOrderIntel) { orderIntelligence() }
        bindClick(root, R.id.featureCustomerInsights) { customerInsights() }
        bindClick(root, R.id.featureProfitExpense) { profitAndExpense() }
        bindClick(root, R.id.featureQuickActions) { quickActions() }
        bindClick(root, R.id.featureGlobalSearch) { globalSearch() }
        bindClick(root, R.id.featureReportExport) { exportReport() }
        bindClick(root, R.id.featureInvoice) { invoiceReceipt() }
        bindClick(root, R.id.featureAdminGuide) { adminGuide() }
        bindClick(root, R.id.featureBiometric) { info("Biometric Lock", "এই অ্যাপে Biometric API dependency আছে, কিন্তু অ্যাপ চালুর সময় lock enforce করার lifecycle ও recovery flow এখনো যুক্ত নেই। শুধু একটি toggle দেখিয়ে নিরাপত্তা চালু হয়েছে বলা নিরাপদ হবে না।") }
        bindClick(root, R.id.featureRoles) { info("Admin Roles", "Admin, Manager, Order Manager ও Product Manager role ইতিমধ্যে ViewModel-এ প্রয়োগ করা আছে। Staff management Sections → Staff থেকে পরিচালনা করুন।") }
        bindClick(root, R.id.featureActivity) { activityHistory() }
        bindClick(root, R.id.featureSyncHealth) { syncHealth() }
        bindClick(root, R.id.featureOffline) { offlineStatus() }
        bindClick(root, R.id.featureBackup) { backupLocalSettings() }
        bindClick(root, R.id.featureInventoryRules) { inventoryRules() }
        bindClick(root, R.id.featureSeo) { seoSettings() }
        bindClick(root, R.id.featureChangeHistory) { activityHistory() }
        bindClick(root, R.id.featureDarkMode) { info("Dark Mode", "বর্তমান অ্যাপ থিম Material 3 Light এবং অনেক স্ক্রিনে নির্দিষ্ট light palette ব্যবহার করা হয়েছে। অসম্পূর্ণ dark theme চালু করলে contrast ও readability ভেঙে যেতে পারে; তাই এখানে নিরাপদভাবে এটি এখনো বন্ধ রাখা হয়েছে।") }
        bindClick(root, R.id.featureDashboard) { info("Custom Dashboard", "Dashboard-এর widget layout এখনো local preference থেকে তৈরি হয় না। এই কার্ডটি বর্তমানে roadmap হিসেবে রাখা হয়েছে।") }
        bindClick(root, R.id.featureSupport) { supportContact() }
        bindClick(root, R.id.featureWebsite) { scrollTo("system") }
        bindClick(root, R.id.featureNotificationInbox) { activityHistory() }
    }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).toInt()

    private fun bindClick(root: View, id: Int, action: () -> Unit) {
        root.findViewById<View>(id)?.setOnClickListener { action() }
    }

    private fun info(title: String, message: String) {
        AlertDialog.Builder(context).setTitle(title).setMessage(message)
            .setPositiveButton("ঠিক আছে", null).show()
    }

    private fun storeHours() {
        val input = EditText(context).apply {
            setText(prefs.getString("store_hours", "প্রতিদিন: সকাল ৯টা – রাত ১০টা") ?: "")
            hint = "যেমন: প্রতিদিন সকাল ৯টা – রাত ১০টা"
            minLines = 2
            AdminUtils.styleFormField(this)
        }
        AlertDialog.Builder(context).setTitle("স্টোর সময়সূচি")
            .setMessage("এটি এই অ্যাডমিন ডিভাইসে সংরক্ষিত থাকবে; ওয়েবসাইটে প্রকাশ হবে না।")
            .setView(input)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("লোকালি সেভ") { _, _ ->
                prefs.edit().putString("store_hours", input.text.toString().trim()).apply()
                info("সেভ হয়েছে", "সময়সূচি এই ডিভাইসে সংরক্ষিত হয়েছে।")
            }.show()
    }

    private fun deliveryCalculator() {
        val amount = EditText(context).apply {
            hint = "অর্ডারের পণ্যমূল্য (৳)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            AdminUtils.styleFormField(this)
        }
        val zone = android.widget.RadioGroup(context).apply {
            orientation = android.widget.RadioGroup.VERTICAL
            addView(android.widget.RadioButton(context).apply { id = View.generateViewId(); text = "ঢাকার ভেতর"; isChecked = true })
            addView(android.widget.RadioButton(context).apply { id = View.generateViewId(); text = "ঢাকার বাইরে" })
        }
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
            addView(amount)
            addView(zone)
        }
        AlertDialog.Builder(context).setTitle("ডেলিভারি ক্যালকুলেটর").setView(container)
            .setNegativeButton("বন্ধ", null)
            .setPositiveButton("হিসাব করুন") { _, _ ->
                val subtotal = amount.text.toString().toDoubleOrNull()
                if (subtotal == null || subtotal < 0) {
                    info("সঠিক অঙ্ক দিন", "অর্ডারের পণ্যমূল্য শূন্য বা তার বেশি হতে হবে।")
                } else {
                    val s = state.settings
                    val delivery = if (zone.checkedRadioButtonId == zone.getChildAt(0).id) s.del_in else s.del_out
                    val free = s.free_delivery_threshold > 0 && subtotal >= s.free_delivery_threshold
                    val charge = if (free) 0.0 else delivery
                    val tax = subtotal * s.tax.coerceIn(0.0, 100.0) / 100.0
                    info("আনুমানিক হিসাব", "পণ্যমূল্য: ${money(subtotal)}\nডেলিভারি: ${money(charge)}\nভ্যাট: ${money(tax)}\nসর্বমোট: ${money(subtotal + charge + tax)}")
                }
            }.show()
    }

    private fun deliveryZones() {
        val s = state.settings
        info("বর্তমান ডেলিভারি জোন", "ঢাকার ভেতর: ${money(s.del_in)}\nঢাকার বাইরে: ${money(s.del_out)}\nফ্রি ডেলিভারি: ${if (s.free_delivery_threshold > 0) money(s.free_delivery_threshold) + " বা বেশি অর্ডারে" else "বন্ধ"}\n\nএগুলো Global Settings-এর বর্তমান সার্ভার কনফিগারেশন।")
    }

    private fun notificationPreferences() {
        val labels = arrayOf("কম স্টক অ্যালার্ট", "অর্ডার সারাংশ", "সিঙ্ক সতর্কতা")
        val keys = arrayOf("notify_stock", "notify_orders", "notify_sync")
        val checks = labels.mapIndexed { index, label ->
            android.widget.CheckBox(context).apply {
                text = label
                isChecked = prefs.getBoolean(keys[index], true)
            }
        }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
            checks.forEach { addView(it) }
        }
        AlertDialog.Builder(context).setTitle("লোকাল নোটিফিকেশন পছন্দ")
            .setMessage("এগুলো এই ডিভাইসে পছন্দ হিসেবে সংরক্ষিত হবে; push notification চালু করবে না.")
            .setView(box)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সেভ") { _, _ ->
                prefs.edit().apply {
                    checks.forEachIndexed { index, check -> putBoolean(keys[index], check.isChecked) }
                }.apply()
            }.show()
    }

    private fun salesIntelligence() {
        val s = state.dashboardStats
        info("Sales Intelligence", "আজকের অর্ডার: ${s.todayOrders}\nআজকের বিক্রি: ${money(s.todaySales)}\nমোট অর্ডার: ${s.totalOrders}\nমোট বিক্রি: ${money(s.totalSales)}")
    }

    private fun lowStock() {
        val threshold = prefs.getInt("low_stock_threshold", 5).coerceAtLeast(0)
        val low = state.products.filter { it.is_active && it.stock <= threshold }.sortedBy { it.stock }
        val body = if (low.isEmpty()) "কম স্টকের পণ্য পাওয়া যায়নি (সীমা: $threshold)।" else
            low.take(40).joinToString("\n") { "• ${it.title}: ${it.stock} টি" } +
                if (low.size > 40) "\nআরও ${low.size - 40}টি পণ্য আছে।" else ""
        info("Low Stock Alert · সীমা $threshold", body)
    }

    private fun orderIntelligence() {
        val orders = state.orders
        val pending = orders.count { it.status == "pending" }
        val cancelled = orders.count { it.status == "cancelled" }
        val delivered = orders.count { it.status == "delivered" }
        val processing = orders.count { it.status in listOf("processing", "shipped") }
        info("Order Intelligence", "পেন্ডিং: $pending\nপ্রসেসিং/শিপড: $processing\nডেলিভার্ড: $delivered\nক্যানসেলড: $cancelled\nমোট: ${orders.size}")
    }

    private fun customerInsights() {
        val users = state.users
        val repeatPhones = state.orders.groupingBy { it.phone }.eachCount().count { it.key.isNotBlank() && it.value > 1 }
        info("Customer Insights", "রেজিস্টার্ড কাস্টমার: ${users.size}\nব্লকড কাস্টমার: ${users.count { it.is_blocked }}\nএকাধিক অর্ডার করেছেন: $repeatPhones জন\nগেস্ট অর্ডার: ${state.orders.count { it.user_id == "guest" }}")
    }

    private fun profitAndExpense() {
        val s = state.dashboardStats
        info("Profit & Expense", "মোট বিক্রি: ${money(s.totalSales)}\nমোট খরচ: ${money(s.totalExpenses)}\nআনুমানিক নেট লাভ: ${money(s.netProfit)}\nসাপ্লায়ার বকেয়া: ${money(s.supplierDue)}\n\nএটি বর্তমান লোড করা ডেটার হিসাব; অ্যাকাউন্টিং স্টেটমেন্ট নয়।")
    }

    private fun quickActions() {
        val actions = arrayOf("স্টোর প্রোফাইল", "পেমেন্ট সেটিংস", "ডেলিভারি ও চার্জ", "সিস্টেম কন্ট্রোল", "স্টোর পলিসি")
        val keys = arrayOf("store", "payment", "delivery", "system", "policies")
        AlertDialog.Builder(context).setTitle("Quick Action Center")
            .setItems(actions) { _, which -> scrollTo(keys[which]) }.show()
    }

    private fun globalSearch() {
        val input = EditText(context).apply {
            hint = "অর্ডার, পণ্য বা কাস্টমারের নাম/ফোন"
            AdminUtils.styleFormField(this)
        }
        AlertDialog.Builder(context).setTitle("Global Search").setView(input)
            .setNegativeButton("বন্ধ", null)
            .setPositiveButton("খুঁজুন") { _, _ ->
                val q = input.text.toString().trim().lowercase()
                if (q.isBlank()) return@setPositiveButton
                val results = buildList {
                    state.orders.filter { it.id.lowercase().contains(q) || it.customer_name.lowercase().contains(q) || it.phone.contains(q) }.take(8)
                        .forEach { add("অর্ডার #${it.id.take(8)} · ${it.customer_name} · ${it.phone}") }
                    state.products.filter { it.title.lowercase().contains(q) }.take(8)
                        .forEach { add("পণ্য · ${it.title} · স্টক ${it.stock}") }
                    state.users.filter { it.name.lowercase().contains(q) || it.phone.contains(q) }.take(8)
                        .forEach { add("কাস্টমার · ${it.name} · ${it.phone}") }
                }
                info("সার্চ ফলাফল", results.take(20).joinToString("\n").ifBlank { "কোনো ফলাফল পাওয়া যায়নি।" })
            }.show()
    }

    private fun exportReport() {
        val rows = mutableListOf("type,id,title,phone,amount,status")
        state.orders.forEach { o ->
            rows += listOf("order", o.id, o.customer_name, o.phone, o.total_amount.toString(), o.status).joinToString(",") { csv(it) }
        }
        state.products.forEach { p ->
            rows += listOf("product", p.id, p.title, "", p.price.toString(), "stock:${p.stock}").joinToString(",") { csv(it) }
        }
        state.users.forEach { u ->
            rows += listOf("customer", u.id, u.name, u.phone, "", if (u.is_blocked) "blocked" else "active").joinToString(",") { csv(it) }
        }
        shareFile("mm_bazaar_report.csv", rows.joinToString("\n"), "text/csv")
    }

    private fun csv(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    private fun invoiceReceipt() {
        val order = state.orders.firstOrNull()
        if (order == null) {
            info("Invoice & Receipt", "ইনভয়েস তৈরির জন্য আগে অর্ডার ডেটা লোড হতে হবে।")
            return
        }
        shareText("MM BAZAAR · ORDER RECEIPT\nঅর্ডার: #${order.id}\nতারিখ: ${order.created_at}\nকাস্টমার: ${order.customer_name}\nফোন: ${order.phone}\nঠিকানা: ${order.address}\n\n" +
            order.items.joinToString("\n") { "${it.title} × ${it.qty} = ${money(it.price * it.qty)}" } +
            "\n\nসাবটোটাল: ${money(order.subtotal)}\nডেলিভারি: ${money(order.delivery_charge)}\nডিসকাউন্ট: ${money(order.discount)}\nভ্যাট: ${money(order.tax)}\nসর্বমোট: ${money(order.total_amount)}")
    }

    private fun adminGuide() {
        info("Admin Guide", "১. Dashboard থেকে বিক্রি ও অর্ডারের সারাংশ দেখুন।\n২. Orders থেকে অর্ডার যাচাই ও স্ট্যাটাস আপডেট করুন।\n৩. Products থেকে পণ্য, মূল্য ও স্টক পরিচালনা করুন।\n৪. Sections থেকে কাস্টমার, কুপন, ব্যানার, স্টাফ ও Activity দেখুন।\n৫. Settings থেকে স্টোর, পেমেন্ট, ডেলিভারি ও পলিসি পরিবর্তন করে Save Settings চাপুন।\n৬. সংবেদনশীল পরিবর্তনের আগে বর্তমান মান যাচাই করুন।")
    }

    private fun activityHistory() {
        val logs = state.logs
        info("Activity History", logs.take(40).joinToString("\n") { "${it.at.take(16)} · ${it.by}: ${it.action}" }.ifBlank { "কোনো activity log লোড হয়নি।" })
    }

    private fun syncHealth() {
        val msg = "Sync চলছে: ${state.isRefreshing}\nঅর্ডার: ${state.orders.size}\nপণ্য: ${state.products.size}\nক্যাটাগরি: ${state.categories.size}\nকাস্টমার: ${state.users.size}\nActivity log: ${state.logs.size}"
        info("Sync Health Monitor", msg)
    }

    private fun offlineStatus() {
        val cachedOrders = state.orders.size
        val cachedProducts = state.products.size
        info("Offline Read-only", "এই মুহূর্তে মেমোরিতে অর্ডার ${cachedOrders}টি এবং পণ্য ${cachedProducts}টি আছে। Orders, Products ও Categories-এর disk cache আছে।\n\nঅফলাইন অবস্থায় write action-গুলো globalভাবে block করা হয়নি; তাই এই স্ক্রিনকে নিরাপদ read-only mode হিসেবে গণ্য করবেন না।")
    }

    private fun backupLocalSettings() {
        val payload = buildString {
            appendLine("{")
            appendLine("  \"format\": \"mm-bazaar-settings-local-v1\",")
            appendLine("  \"storeHours\": ${Json.encodeToString(prefs.getString("store_hours", "") ?: "")},")
            appendLine("  \"lowStockThreshold\": ${prefs.getInt("low_stock_threshold", 5)},")
            appendLine("  \"notifyStock\": ${prefs.getBoolean("notify_stock", true)},")
            appendLine("  \"notifyOrders\": ${prefs.getBoolean("notify_orders", true)},")
            appendLine("  \"notifySync\": ${prefs.getBoolean("notify_sync", true)}")
            append("}")
        }
        shareFile("mm_bazaar_local_settings_backup.json", payload, "application/json")
    }

    private fun inventoryRules() {
        val input = EditText(context).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(prefs.getInt("low_stock_threshold", 5).toString())
            hint = "কম স্টকের সীমা"
            AdminUtils.styleFormField(this)
        }
        AlertDialog.Builder(context).setTitle("Inventory Rules")
            .setMessage("যে পরিমাণ বা তার নিচে স্টক থাকলে Low Stock Alert-এ দেখাবে।")
            .setView(input).setNegativeButton("বাতিল", null)
            .setPositiveButton("সেভ") { _, _ ->
                val value = input.text.toString().toIntOrNull()
                if (value == null || value < 0) info("ভুল মান", "শূন্য বা ধনাত্মক পূর্ণসংখ্যা দিন।")
                else prefs.edit().putInt("low_stock_threshold", value).apply()
            }.show()
    }

    private fun seoSettings() {
        val settings = state.settings
        val title = EditText(context).apply {
            setText(settings.seo_title)
            hint = "Meta title"
            AdminUtils.styleFormField(this)
        }
        val desc = EditText(context).apply {
            setText(settings.seo_desc)
            hint = "Meta description"
            minLines = 3
            AdminUtils.styleFormField(this)
        }
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), 0)
            addView(title)
            addView(desc)
        }
        AlertDialog.Builder(context).setTitle("SEO & Social Metadata").setView(box)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সার্ভারে সেভ") { _, _ ->
                saveSettings(
                    settings.copy(
                        seo_title = title.text.toString().trim(),
                        seo_desc = desc.text.toString().trim()
                    )
                )
            }.show()
    }

    private fun supportContact() {
        val settings = state.settings
        val whatsapp = settings.whatsapp.trim()
        val phone = settings.phone.trim()
        if (whatsapp.isNotBlank()) {
            runCatching { AdminUtils.openWhatsApp(context, whatsapp, "হ্যালো, MM BAZAAR অ্যাডমিন সাপোর্ট প্রয়োজন।") }
                .onFailure { info("Customer Support", "WhatsApp খোলা যায়নি। নম্বরটি যাচাই করুন।") }
        } else if (phone.isNotBlank()) {
            runCatching { fragment.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
                .onFailure { info("Customer Support", "এই ডিভাইসে ফোন অ্যাপ খোলা যায়নি।") }
        } else {
            info("Customer Support", "Settings → Store Profile থেকে ফোন বা WhatsApp নম্বর যোগ করুন।")
        }
    }

    private fun shareText(text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        fragment.startActivity(Intent.createChooser(intent, "শেয়ার করুন"))
    }

    private fun shareFile(name: String, content: String, mime: String) {
        runCatching {
            val file = File(context.cacheDir, name)
            file.writeText(content, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            fragment.startActivity(Intent.createChooser(intent, "ফাইল শেয়ার / সেভ করুন"))
        }.onFailure { info("ফাইল তৈরি হয়নি", it.message ?: "অজানা সমস্যা") }
    }
}
