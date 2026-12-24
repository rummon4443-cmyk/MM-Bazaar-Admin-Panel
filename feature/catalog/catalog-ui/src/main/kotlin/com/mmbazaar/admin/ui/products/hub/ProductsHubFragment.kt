package com.mmbazaar.admin.ui.products

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.mmbazaar.admin.ui.AdminNavigator

/**
 * Product feature landing page. Each action leaves this hub and opens its own screen.
 * The hub intentionally contains navigation only; it owns no catalog business logic.
 */
class ProductsHubFragment : Fragment() {

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        val navy = Color.rgb(11, 59, 130)
        val ink = Color.rgb(28, 42, 61)
        val muted = Color.rgb(104, 119, 139)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 247, 251))
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(20))
            setBackgroundColor(navy)
        }
        header.addView(TextView(context).apply {
            text = "প্রোডাক্ট ম্যানেজমেন্ট"
            textSize = 21f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        header.addView(TextView(context).apply {
            text = "প্রতিটি কাজ আলাদা স্ক্রিন থেকে পরিচালনা করুন"
            textSize = 13f
            setTextColor(Color.rgb(220, 232, 250))
            setPadding(0, dp(5), 0, 0)
        })
        root.addView(header)

        val scroll = ScrollView(context).apply { clipToPadding = false }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(28))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        fun section(title: String, subtitle: String) {
            content.addView(TextView(context).apply {
                text = title
                textSize = 15f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ink)
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            content.addView(TextView(context).apply {
                text = subtitle
                textSize = 12f
                setTextColor(muted)
                setPadding(0, dp(3), 0, dp(10))
            })
        }

        fun action(title: String, description: String, icon: String, tint: Int, click: () -> Unit) {
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(15).toFloat()
                    setStroke(dp(1), Color.rgb(226, 232, 240))
                }
                isClickable = true
                isFocusable = true
                elevation = dp(1).toFloat()
                setOnClickListener { click() }
            }
            val badge = TextView(context).apply {
                text = icon
                textSize = 19f
                gravity = Gravity.CENTER
                setTextColor(tint)
                background = GradientDrawable().apply {
                    setColor(Color.argb(22, Color.red(tint), Color.green(tint), Color.blue(tint)))
                    cornerRadius = dp(12).toFloat()
                }
            }
            card.addView(badge, LinearLayout.LayoutParams(dp(46), dp(46)))
            val labels = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(4), 0)
            }
            labels.addView(TextView(context).apply {
                text = title
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ink)
            })
            labels.addView(TextView(context).apply {
                text = description
                textSize = 11f
                setTextColor(muted)
                setPadding(0, dp(3), 0, 0)
            })
            card.addView(labels, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(TextView(context).apply {
                text = "›"
                textSize = 25f
                setTextColor(muted)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(24), -1))
            content.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(9)
            })
        }

        val navigator = activity as? AdminNavigator
        section("পণ্য", "পণ্য দেখা, খোঁজা এবং নতুন পণ্য পরিচালনা")
        action("পণ্যের তালিকা", "সব পণ্য, সার্চ, স্ট্যাটাস ও ফিল্টার", "▦", navy) {
            navigator?.openProductList("product-list")
        }
        action("নতুন পণ্য যোগ", "নতুন পণ্যের তথ্য ও ছবি সংরক্ষণ", "+", Color.rgb(16, 132, 91)) {
            navigator?.openProductCreate("product-create")
        }
        action("স্টক ম্যানেজমেন্ট", "সব পণ্যের মজুত বাড়ানো, কমানো ও যাচাই", "▣", Color.rgb(22, 132, 112)) {
            navigator?.openProductTool("stock", "product-stock")
        }
        action("নিজস্ব পণ্য", "নিজস্ব পণ্যের আলাদা তালিকা ও ব্যবস্থাপনা", "▤", Color.rgb(15, 118, 110)) {
            navigator?.openOwnProducts("own-products")
        }
        action("সাপ্লায়ার পণ্য", "সাপ্লায়ার থেকে আসা পণ্যের আলাদা তালিকা", "▣", Color.rgb(102, 78, 190)) {
            navigator?.openSupplierProducts("supplier-products")
        }

        section("ক্যাটাগরি", "ক্যাটাগরি ও পণ্যের শ্রেণিবিন্যাস")
        action("ক্যাটাগরি ম্যানেজমেন্ট", "তৈরি, সম্পাদনা, সাজানো ও সক্রিয়তা", "▤", Color.rgb(102, 78, 190)) {
            navigator?.openSection("categories")
        }

        section("ক্যাটালগ টুলস", "সহায়ক টুলগুলো আলাদা জায়গা থেকে চালান")
        action("ক্যাটালগ স্টুডিও", "ক্যাটালগ কনটেন্ট ও মিডিয়া ব্যবস্থাপনা", "✦", Color.rgb(15, 118, 110)) {
            navigator?.openSection("catalogstudio")
        }
        action("ক্যাটাগরি AI অডিট", "AI দিয়ে পণ্যের ক্যাটাগরি যাচাই", "◎", Color.rgb(118, 81, 200)) {
            navigator?.openProductTool("ai-audit", "product-ai-audit")
        }
        action("ক্যাটাগরি রিভিউ", "অনিশ্চিত ক্যাটাগরি অনুমোদন বা সংশোধন", "✓", Color.rgb(194, 119, 23)) {
            navigator?.openProductTool("category-review", "product-category-review")
        }
        action("প্রোডাক্ট নোটিফিকেশন", "কম স্টক, স্টক শেষ ও রিভিউ সতর্কতা", "♢", Color.rgb(190, 54, 75)) {
            navigator?.openProductTool("notifications", "product-notifications")
        }
        return root
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
