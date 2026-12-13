package com.mmbazaar.admin.data.filter

import java.text.Normalizer
import java.util.Locale

/**
 * Platform-independent product search normalization and Bengali/English synonyms.
 * Keep the synonym groups behavior-compatible with the previous AdminUtils policy.
 */
object AdminSearchText {
    private val SMART_SYNONYMS = listOf(
        listOf("ঘড়ি","ঘড়ি","watch","watches","smartwatch","clock","timepiece"),
        listOf("জুতা","স্যান্ডেল","স্নিকার","shoe","shoes","sandal","sandals","sneaker","footwear","boot","loafer"),
        listOf("চশমা","সানগ্লাস","glass","glasses","sunglass","sunglasses","eyewear"),
        listOf("পারফিউম","সুগন্ধি","আতর","বডি স্প্রে","perfume","perfumes","fragrance","attar","spray","cologne"),
        listOf("ব্যাগ","মানিব্যাগ","পার্স","ব্যাকপ্যাক","bag","bags","purse","backpack","wallet","handbag"),
        listOf("জামা","শার্ট","টিশার্ট","টি-শার্ট","গেঞ্জি","প্যান্ট","পাঞ্জাবি","shirt","t-shirt","tshirt","polo","pant","pants","panjabi","jeans","men","mens"),
        listOf("শাড়ি","শাড়ী","শাড়ি","থ্রি পিস","বোরকা","হিজাব","কুর্তি","মহিলা","মেয়ে","মেয়ে","women","womens","lady","ladies","saree","kurti","borka","hijab","dress"),
        listOf("বিউটি","ক্রিম","ত্বক","মেকআপ","লিপস্টিক","ফেসওয়াশ","beauty","skin","skincare","cream","serum","cosmetic","cosmetics","makeup","facewash"),
        listOf("গয়না","গয়না","গহনা","আংটি","চুড়ি","চুরি","নেকলেস","jewel","jewelry","jewellery","gold","ring","necklace","bangle","earring"),
        listOf("মোবাইল","ফোন","ইলেকট্রনিক্স","হেডফোন","এয়ারবাড","চার্জার","mobile","phone","electronic","electronics","gadget","gadgets","headphone","earbuds","airpods","charger","speaker"),
        listOf("খেলনা","বাচ্চা","toy","toys","kid","kids","baby"),
        listOf("খাতা","বই","কলম","স্টেশনারি","stationery","book","books","pen","notebook"),
        listOf("রান্না","কিচেন","বোতল","ফ্লাস্ক","kitchen","cook","cookware","utensil","bottle","flask","blender"),
        listOf("ঘর","হোম","লাইট","ল্যাম্প","চাদর","home","living","decor","furniture","lamp","bedsheet"),
        listOf("খাবার","ফুড","গ্রোসারি","food","grocery","snack","honey","tea"),
        listOf("ব্যায়াম","ব্যায়াম","স্বাস্থ্য","ফিটনেস","health","fitness","gym")
    )

    fun nfc(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    fun getSmartSearchTokens(rawTerm: String): List<String> {
        val norm = nfc(rawTerm).trim()
        if (norm.isEmpty()) return emptyList()
        val tokens = linkedSetOf(norm)
        for (group in SMART_SYNONYMS) {
            val ng = group.map { nfc(it) }
            if (ng.any { it.contains(norm) || (norm.length >= 2 && norm.contains(it)) }) {
                tokens.addAll(ng)
            }
        }
        return tokens.toList()
    }

    fun nfc(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFC).lowercase(Locale.ROOT)

    fun getSmartSearchTokens(rawTerm: String): List<String> {
        val norm = nfc(rawTerm).trim()
        if (norm.isEmpty()) return emptyList()
        val tokens = linkedSetOf(norm)
        for (group in SMART_SYNONYMS) {
            val normalizedGroup = group.map { nfc(it) }
            if (normalizedGroup.any { it.contains(norm) || (norm.length >= 2 && norm.contains(it)) }) {
                tokens.addAll(normalizedGroup)
            }
        }
        return tokens.toList()
    }
}
