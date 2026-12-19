package com.mmbazaar.admin.ui.customers

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.Manifest
import android.media.MediaRecorder
import java.io.File
import androidx.core.content.ContextCompat
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mmbazaar.admin.data.model.ChatMessage
import com.mmbazaar.admin.data.model.ChatThread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Native WhatsApp-inspired Live Chat using the existing authenticated chat backend. */
// WhatsApp-style customer support chat. Group chat and voice/video calls are intentionally out of scope.
class WhatsAppChatFragment : Fragment() {
    private val vm: CustomerViewModel by activityViewModels()
    private var root: FrameLayout? = null
    private var activeChat: ChatThread? = null
    private var poll: Job? = null
    private var search = ""
    private var unreadOnly = false
    private var inboxAdapter: InboxAdapter? = null
    private var messageAdapter: MessageAdapter? = null
    private var messageList: RecyclerView? = null
    private var countView: TextView? = null
    private var searchView: EditText? = null
    private var replyTarget: ChatMessage? = null
    private var replyPreview: TextView? = null
    private var statusView: TextView? = null
    private var lastTypingUpdate = 0L
    private var lastPresenceHeartbeat = 0L
    private var voiceRecorder: MediaRecorder? = null
    private var voiceFile: File? = null
    private val voicePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceRecording() else Toast.makeText(requireContext(), "ভয়েস মেসেজের জন্য মাইক্রোফোন অনুমতি প্রয়োজন", Toast.LENGTH_SHORT).show()
    }
    private val attachmentPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val chat = activeChat
        if (uri != null && chat != null) {
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching {
                    val resolver = requireContext().contentResolver
                    val mime = resolver.getType(uri) ?: "application/octet-stream"
                    val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
                        val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
                    } ?: "attachment"
                    val bytes = withContext(Dispatchers.IO) {
                        resolver.openInputStream(uri)?.use { it.readBytes() } ?: error("ফাইল পড়া যায়নি")
                    }
                    vm.sendAdminChatAttachment(chat.id, name, mime, bytes)
                    showMessages(vm.fetchChatMessages(chat.id), false)
                    vm.refreshChats().join()
                    Toast.makeText(requireContext(), "ফাইল পাঠানো হয়েছে", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(requireContext(), it.message ?: "ফাইল পাঠানো যায়নি", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private val green = Color.rgb(7, 94, 84)
    private val pale = Color.rgb(239, 242, 245)
    private val ink = Color.rgb(25, 39, 52)
    private val muted = Color.rgb(105, 120, 128)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View =
        FrameLayout(requireContext()).apply { setBackgroundColor(pale); root = this }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        renderInbox()
        viewLifecycleOwner.lifecycleScope.launch { vm.refreshChats().join(); showInboxRows() }
        poll = viewLifecycleOwner.lifecycleScope.launch {
            while (isActive) {
                val chat = activeChat
                if (chat == null) {
                    runCatching { vm.refreshChats().join() }
                    showInboxRows()
                } else {
                    val heartbeatNow = System.currentTimeMillis()
                    if (heartbeatNow - lastPresenceHeartbeat > 20_000L) {
                        lastPresenceHeartbeat = heartbeatNow
                        runCatching { vm.updateChatPresence(chat.id, true) }
                    }
                    runCatching {
                        val presence = vm.fetchChatPresence(chat.id).firstOrNull { it.role == "customer" }
                        statusView?.text = when {
                            presence?.is_online == true && (presence?.typing_until?.let { until -> runCatching { parse(until)?.time?.let { it > System.currentTimeMillis() } == true }.getOrDefault(false) } == true) -> "টাইপ করছেন..."
                            presence?.is_online == true -> "অনলাইনে"
                            else -> chat.phone.ifBlank { "সর্বশেষ দেখা যায়নি" }
                        }
                    }
                    runCatching { showMessages(vm.fetchChatMessages(chat.id), true) }
                }
                delay(if (activeChat == null) 5_000 else 2_500)
            }
        }
    }

    private fun renderInbox() {
        activeChat?.let { chat -> viewLifecycleOwner.lifecycleScope.launch { runCatching { vm.updateChatPresence(chat.id, false) } } }
        activeChat = null
        root?.removeAllViews()
        val c = requireContext()
        val page = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        root?.addView(page, FrameLayout.LayoutParams(-1, -1))

        val header = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(12), dp(12), dp(12)); setBackgroundColor(green)
        }
        val titles = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        titles.addView(text("এডমিন ইনবক্স", 22, Color.WHITE, true))
        titles.addView(text("MM BAZAAR • সকল গ্রাহকের ব্যক্তিগত ইনবক্স", 11, Color.rgb(205, 232, 224), false))
        header.addView(titles, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(action("⌕", "চ্যাট খুঁজুন") {
            searchView?.visibility = if (searchView?.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        })
        header.addView(action("↻", "রিফ্রেশ") {
            viewLifecycleOwner.lifecycleScope.launch { vm.refreshChats().join(); showInboxRows() }
        })
        page.addView(header)

        val tabs = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8)); setBackgroundColor(green)
        }
        val all = text("সব চ্যাট", 13, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; background = rounded(Color.WHITE, 22)
            setPadding(0, dp(9), 0, dp(9))
            setOnClickListener { unreadOnly = false; styleTabs(tabs); showInboxRows() }
        }
        val unread = text("অপঠিত", 13, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; background = rounded(Color.TRANSPARENT, 22)
            setPadding(0, dp(9), 0, dp(9))
            setOnClickListener { unreadOnly = true; styleTabs(tabs); showInboxRows() }
        }
        tabs.addView(all, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(8) })
        tabs.addView(unread, LinearLayout.LayoutParams(0, dp(38), 1f))
        page.addView(tabs)

        searchView = EditText(c).apply {
            hint = "নাম, ফোন বা মেসেজ খুঁজুন"; textSize = 14f; setSingleLine(true)
            setTextColor(ink); setHintTextColor(muted); setPadding(dp(16), 0, dp(16), 0)
            background = rounded(Color.rgb(245, 247, 248), 24); visibility = View.GONE
            doAfterTextChanged { search = it?.toString()?.trim().orEmpty(); showInboxRows() }
        }
        page.addView(searchView, LinearLayout.LayoutParams(-1, dp(46)).apply {
            setMargins(dp(14), dp(10), dp(14), dp(5))
        })
        countView = text("", 11, muted, false).apply { setPadding(dp(18), dp(8), dp(18), dp(5)) }
        page.addView(countView)
        val list = RecyclerView(c).apply {
            layoutManager = LinearLayoutManager(c); clipToPadding = false
            setPadding(0, 0, 0, dp(10)); overScrollMode = View.OVER_SCROLL_NEVER
        }
        inboxAdapter = InboxAdapter { openChat(it) }
        list.adapter = inboxAdapter
        page.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        styleTabs(tabs)
        showInboxRows()
    }

    private fun styleTabs(tabs: LinearLayout) {
        val all = tabs.getChildAt(0) as? TextView ?: return
        val unread = tabs.getChildAt(1) as? TextView ?: return
        all.background = rounded(if (!unreadOnly) Color.WHITE else Color.TRANSPARENT, 22)
        unread.background = rounded(if (unreadOnly) Color.WHITE else Color.TRANSPARENT, 22)
        all.setTextColor(if (!unreadOnly) green else Color.WHITE)
        unread.setTextColor(if (unreadOnly) green else Color.WHITE)
    }

    private fun showInboxRows() {
        val rows = vm.chats.value.filter { !unreadOnly || it.unread_for_admin }
            .filter { search.isBlank() || it.user_name.contains(search, true) ||
                it.phone.contains(search, true) || it.last_message.contains(search, true) }
            .sortedWith(compareByDescending<ChatThread> { it.is_pinned }.thenByDescending { it.updated_at })
        inboxAdapter?.submit(rows)
        countView?.text = if (unreadOnly) "অপঠিত ${rows.size}টি" else "সব কথোপকথন ${rows.size}টি"
    }

    private fun openChat(chat: ChatThread) {
        activeChat = chat
        renderConversation(chat)
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching { vm.markChatRead(chat.id) }
            runCatching { vm.updateChatPresence(chat.id, true) }
            runCatching { showMessages(vm.fetchChatMessages(chat.id), false) }
        }
    }

    private fun renderConversation(chat: ChatThread) {
        root?.removeAllViews()
        val c = requireContext()
        val page = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(pale) }
        root?.addView(page, FrameLayout.LayoutParams(-1, -1))

        val bar = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(7), dp(8), dp(7)); setBackgroundColor(green)
        }
        bar.addView(action("‹", "চ্যাট তালিকায় ফিরুন") { renderInbox() })
        val avatar = text(chat.user_name.firstOrNull()?.uppercase() ?: "C", 18, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; background = rounded(Color.rgb(89, 146, 129), 40)
        }
        bar.addView(avatar, LinearLayout.LayoutParams(dp(42), dp(42)).apply { marginEnd = dp(10) })
        val nameBlock = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
        nameBlock.addView(text(chat.user_name.ifBlank { "কাস্টমার" }, 16, Color.WHITE, true))
        statusView = text(chat.phone.ifBlank { "MM BAZAAR কাস্টমার" }, 11, Color.rgb(206, 229, 223), false)
        nameBlock.addView(statusView)
        bar.addView(nameBlock, LinearLayout.LayoutParams(0, -2, 1f))
        if (chat.phone.isNotBlank()) bar.addView(action("☎", "কল করুন") {
            runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${chat.phone}"))) }
        })
        bar.addView(action("⋮", "চ্যাট সেটিংস") {
            val options = arrayOf(
                if (chat.is_archived) "আর্কাইভ থেকে ফেরান" else "চ্যাট আর্কাইভ করুন",
                if (chat.is_muted) "নোটিফিকেশন চালু করুন" else "নোটিফিকেশন বন্ধ করুন",
                if (chat.is_pinned) "চ্যাট আনপিন করুন" else "চ্যাট পিন করুন",
                "কাস্টমারের তথ্য"
            )
            androidx.appcompat.app.AlertDialog.Builder(c).setTitle(chat.user_name)
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> viewLifecycleOwner.lifecycleScope.launch {
                            runCatching { vm.updateChatPreferences(chat.id, archived = !chat.is_archived); vm.refreshChats().join() }
                                .onFailure { Toast.makeText(c, "আর্কাইভ আপডেট হয়নি", Toast.LENGTH_SHORT).show() }
                        }
                        1 -> viewLifecycleOwner.lifecycleScope.launch {
                            runCatching { vm.updateChatPreferences(chat.id, muted = !chat.is_muted); vm.refreshChats().join() }
                                .onFailure { Toast.makeText(c, "নোটিফিকেশন সেটিংস আপডেট হয়নি", Toast.LENGTH_SHORT).show() }
                        }
                        2 -> viewLifecycleOwner.lifecycleScope.launch {
                            runCatching { vm.updateChatPreferences(chat.id, pinned = !chat.is_pinned); vm.refreshChats().join() }
                                .onFailure { Toast.makeText(c, "পিন আপডেট হয়নি", Toast.LENGTH_SHORT).show() }
                        }
                        3 -> androidx.appcompat.app.AlertDialog.Builder(c).setTitle(chat.user_name)
                            .setMessage("ফোন: " + chat.phone.ifBlank { "নেই" } + "\\nইমেইল: " + chat.email.ifBlank { "নেই" })
                            .setPositiveButton("বন্ধ", null).show()
                    }
                }.show()
        })
        page.addView(bar)

        page.addView(text("MM BAZAAR সাপোর্ট কথোপকথন", 10, muted, false).apply {
            gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(8))
            background = rounded(Color.rgb(255, 249, 196), 8)
        }, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(22), dp(10), dp(22), dp(6)) })

        val list = RecyclerView(c).apply {
            layoutManager = LinearLayoutManager(c).also { it.stackFromEnd = true }
            setPadding(dp(10), dp(6), dp(10), dp(8)); clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        messageAdapter = MessageAdapter(c, { path ->
            viewLifecycleOwner.lifecycleScope.launch {
                runCatching {
                    val url = vm.createChatAttachmentSignedUrl(path)
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }.onFailure {
                    Toast.makeText(requireContext(), "ফাইল খোলা যায়নি", Toast.LENGTH_SHORT).show()
                }
            }
        }, { message -> showMessageActions(chat, message) })
        list.adapter = messageAdapter
        messageList = list
        page.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))

        val composerBlock = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(pale) }
        replyPreview = text("", 11, green, true).apply {
            setPadding(dp(14), dp(7), dp(14), dp(5)); visibility = View.GONE
            setOnClickListener { replyTarget = null; visibility = View.GONE }
        }
        composerBlock.addView(replyPreview)
        val composer = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(7), dp(8), dp(7)); setBackgroundColor(pale)
        }
        val input = EditText(c).apply {
            hint = "মেসেজ লিখুন"; textSize = 15f; minLines = 1; maxLines = 4
            setTextColor(ink); setHintTextColor(muted); setPadding(dp(15), dp(9), dp(15), dp(9))
            background = rounded(Color.WHITE, 24)
            imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEND
        }
        input.doAfterTextChanged {
            val now = System.currentTimeMillis()
            if (now - lastTypingUpdate > 1500L) {
                lastTypingUpdate = now
                viewLifecycleOwner.lifecycleScope.launch { runCatching { vm.updateChatPresence(chat.id, true, true) } }
            }
        }
        composer.addView(input, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
        composer.addView(action("🎙", "ভয়েস মেসেজ রেকর্ড করুন") {
            if (voiceRecorder != null) stopVoiceRecording()
            else if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) startVoiceRecording()
            else voicePermission.launch(Manifest.permission.RECORD_AUDIO)
        })
        composer.addView(action("＋", "ছবি, ভিডিও, অডিও বা ডকুমেন্ট যুক্ত করুন") {
            attachmentPicker.launch(arrayOf("image/*", "video/*", "audio/*", "application/pdf", "text/plain", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        })
        val send = text("➤", 21, Color.WHITE, true).apply {
            gravity = Gravity.CENTER; background = rounded(green, 28)
            contentDescription = "মেসেজ পাঠান"
        }
        composer.addView(send, LinearLayout.LayoutParams(dp(48), dp(48)))
        send.setOnClickListener {
            val body = input.text?.toString()?.trim().orEmpty()
            if (body.isNotBlank()) {
                send.isEnabled = false
                viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { vm.sendAdminChat(chat.id, body, replyTarget?.id) }
                        .onSuccess {
                            input.text?.clear()
                            replyTarget = null
                            replyPreview?.visibility = View.GONE
                            showMessages(vm.fetchChatMessages(chat.id), false)
                            vm.refreshChats().join()
                        }
                        .onFailure {
                            androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                .setMessage("মেসেজ পাঠানো যায়নি: ${it.message}")
                                .setPositiveButton("ঠিক আছে", null).show()
                        }
                    send.isEnabled = true
                }
            }
        }
        input.setOnEditorActionListener { _, id, _ ->
            if (id == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) { send.performClick(); true } else false
        }
        composerBlock.addView(composer)
        page.addView(composerBlock)
    }

    private fun startVoiceRecording() {
        runCatching {
            val output = File(requireContext().cacheDir, "admin-voice-${System.currentTimeMillis()}.m4a")
            val recorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) MediaRecorder(requireContext()) else MediaRecorder()
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(64000)
            recorder.setAudioSamplingRate(44100)
            recorder.setOutputFile(output.absolutePath)
            recorder.prepare()
            recorder.start()
            voiceRecorder = recorder
            voiceFile = output
            Toast.makeText(requireContext(), "ভয়েস রেকর্ড হচ্ছে। মাইক্রোফোন আবার চাপলে পাঠানো হবে", Toast.LENGTH_SHORT).show()
        }.onFailure { Toast.makeText(requireContext(), "রেকর্ডিং শুরু করা যায়নি", Toast.LENGTH_SHORT).show() }
    }

    private fun stopVoiceRecording() {
        val recorder = voiceRecorder ?: return
        val file = voiceFile
        voiceRecorder = null
        runCatching { recorder.stop() }
        recorder.release()
        voiceFile = null
        val chat = activeChat ?: return
        if (file == null || !file.exists() || file.length() == 0L) return
        viewLifecycleOwner.lifecycleScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                vm.sendAdminChatAttachment(chat.id, file.name, "audio/mp4", bytes)
                showMessages(vm.fetchChatMessages(chat.id), false)
                vm.refreshChats().join()
                Toast.makeText(requireContext(), "ভয়েস মেসেজ পাঠানো হয়েছে", Toast.LENGTH_SHORT).show()
            }.onFailure { Toast.makeText(requireContext(), "ভয়েস মেসেজ পাঠানো যায়নি: ${it.message}", Toast.LENGTH_LONG).show() }
            file.delete()
        }
    }

    private fun showMessageActions(chat: ChatThread, message: ChatMessage) {
        val own = message.sender_id == "admin" && message.deleted_at.isBlank()
        val options = if (own) arrayOf("উত্তর দিন", "❤️ রিঅ্যাক্ট", "⭐ Star / Unstar", "সম্পাদনা", "মুছে ফেলুন", "ফরওয়ার্ড", "কপি করুন")
            else arrayOf("উত্তর দিন", "❤️ রিঅ্যাক্ট", "⭐ Star / Unstar", "ফরওয়ার্ড", "কপি করুন")
        androidx.appcompat.app.AlertDialog.Builder(requireContext()).setItems(options) { _, which ->
            when (options[which]) {
                "উত্তর দিন" -> {
                    replyTarget = message
                    replyPreview?.text = "↪ " + message.text.ifBlank { message.attachment_name.ifBlank { "সংযুক্ত মেসেজ" } } + "  •  বন্ধ করতে ট্যাপ করুন"
                    replyPreview?.visibility = View.VISIBLE
                }
                "❤️ রিঅ্যাক্ট" -> viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { vm.toggleChatReaction(chat.id, message.id, "❤️") }
                        .onSuccess { Toast.makeText(requireContext(), "❤️ রিঅ্যাকশন যোগ হয়েছে", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(requireContext(), "রিঅ্যাকশন দেওয়া যায়নি", Toast.LENGTH_SHORT).show() }
                }
                "⭐ Star / Unstar" -> viewLifecycleOwner.lifecycleScope.launch {
                    runCatching { vm.toggleChatMessageStar(chat.id, message.id) }
                        .onSuccess { showMessages(vm.fetchChatMessages(chat.id), true); Toast.makeText(requireContext(), "Starred তালিকা আপডেট হয়েছে", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(requireContext(), "Starred মেসেজ সংরক্ষণ হয়নি", Toast.LENGTH_SHORT).show() }
                }
                "সম্পাদনা" -> {
                    val edit = EditText(requireContext()).apply {
                        setText(message.text)
                        setSelection(message.text.length)
                    }
                    androidx.appcompat.app.AlertDialog.Builder(requireContext())
                        .setTitle("মেসেজ সম্পাদনা")
                        .setView(edit)
                        .setNegativeButton("বাতিল", null)
                        .setPositiveButton("সংরক্ষণ") { _, _ ->
                            viewLifecycleOwner.lifecycleScope.launch {
                                runCatching { vm.editAdminChatMessage(message.id, edit.text.toString()) }
                                    .onSuccess { showMessages(vm.fetchChatMessages(chat.id), true) }
                                    .onFailure { Toast.makeText(requireContext(), "মেসেজ সম্পাদনা হয়নি", Toast.LENGTH_SHORT).show() }
                            }
                        }.show()
                }
                "মুছে ফেলুন" -> androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setMessage("এই মেসেজটি মুছে ফেলবেন?")
                    .setNegativeButton("না", null)
                    .setPositiveButton("মুছুন") { _, _ ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            runCatching { vm.deleteAdminChatMessage(message.id) }
                                .onSuccess { showMessages(vm.fetchChatMessages(chat.id), true) }
                                .onFailure { Toast.makeText(requireContext(), "মেসেজ মুছতে পারেনি", Toast.LENGTH_SHORT).show() }
                        }
                    }.show()
                "ফরওয়ার্ড" -> viewLifecycleOwner.lifecycleScope.launch {
                    val forwarded = "↪ ফরওয়ার্ডেড: " + message.text.ifBlank { message.attachment_name.ifBlank { "সংযুক্ত মেসেজ" } }
                    runCatching { vm.sendAdminChat(chat.id, forwarded) }
                        .onSuccess { showMessages(vm.fetchChatMessages(chat.id), true) }
                        .onFailure { Toast.makeText(requireContext(), "ফরওয়ার্ড করা যায়নি", Toast.LENGTH_SHORT).show() }
                }
                "কপি করুন" -> {
                    val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("chat message", message.text))
                    Toast.makeText(requireContext(), "মেসেজ কপি হয়েছে", Toast.LENGTH_SHORT).show()
                }
            }
        }.show()
    }

    private fun showMessages(rows: List<ChatMessage>, preserveScroll: Boolean) {
        val adapter = messageAdapter ?: return
        val list = messageList ?: return
        val atBottom = (list.layoutManager as? LinearLayoutManager)?.findLastVisibleItemPosition()
            ?.let { it >= adapter.itemCount - 2 } ?: true
        adapter.submit(rows)
        if (!preserveScroll || atBottom) list.post { if (adapter.itemCount > 0) list.scrollToPosition(adapter.itemCount - 1) }
    }

    private fun action(symbol: String, description: String, click: () -> Unit) =
        text(symbol, 24, Color.WHITE, false).apply {
            gravity = Gravity.CENTER; contentDescription = description
            setPadding(dp(9), 0, dp(9), 0); setOnClickListener { click() }
        }

    private fun text(value: String, size: Int, color: Int, bold: Boolean) =
        TextView(requireContext()).apply {
            text = value; textSize = size.toFloat(); setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            maxLines = 2
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        poll?.cancel(); poll = null
        activeChat?.let { chat -> viewLifecycleOwner.lifecycleScope.launch { runCatching { vm.updateChatPresence(chat.id, false) } } }
        voiceRecorder?.let { runCatching { it.stop() }; it.release() }; voiceRecorder = null
        voiceFile?.delete(); voiceFile = null
        root = null; inboxAdapter = null; messageAdapter = null
        messageList = null; countView = null; searchView = null
        super.onDestroyView()
    }

    private class InboxAdapter(private val click: (ChatThread) -> Unit) : RecyclerView.Adapter<InboxAdapter.Holder>() {
        private val rows = mutableListOf<ChatThread>()
        fun submit(items: List<ChatThread>) { rows.clear(); rows.addAll(items); notifyDataSetChanged() }
        override fun getItemCount() = rows.size
        override fun onCreateViewHolder(parent: ViewGroup, type: Int): Holder {
            val c = parent.context; val d = c.resources.displayMetrics.density
            fun px(v: Int) = (v * d).toInt()
            val row = LinearLayout(c).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(px(14), px(10), px(14), px(10)); setBackgroundColor(Color.WHITE)
            }
            val avatar = TextView(c).apply {
                gravity = Gravity.CENTER; textSize = 19f; typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
                background = GradientDrawable().apply { setColor(Color.rgb(89,146,129)); shape = GradientDrawable.OVAL }
            }
            row.addView(avatar, LinearLayout.LayoutParams(px(52), px(52)))
            val block = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL }
            val top = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL }
            val name = TextView(c).apply { textSize = 15f; setTextColor(Color.rgb(25,39,52)); typeface = Typeface.DEFAULT_BOLD; maxLines = 1 }
            val time = TextView(c).apply { textSize = 10f; setTextColor(Color.rgb(7,94,84)) }
            top.addView(name, LinearLayout.LayoutParams(0, -2, 1f)); top.addView(time)
            val preview = TextView(c).apply { textSize = 12f; setTextColor(Color.rgb(102,119,129)); maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
            block.addView(top); block.addView(preview, LinearLayout.LayoutParams(-1, -2).apply { topMargin = px(5) })
            row.addView(block, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = px(13) })
            val dot = TextView(c).apply { text = "●"; textSize = 12f; setTextColor(Color.rgb(37,177,109)) }
            row.addView(dot)
            return Holder(row, avatar, name, time, preview, dot)
        }
        override fun onBindViewHolder(h: Holder, p: Int) {
            val item = rows[p]
            h.avatar.text = item.user_name.firstOrNull()?.uppercase() ?: "C"
            h.name.text = item.user_name.ifBlank { "কাস্টমার" }
            h.preview.text = (if (item.is_archived) "📦 আর্কাইভ • " else "") + (if (item.is_pinned) "📌 " else "") + item.last_message.ifBlank { "এখনো কোনো মেসেজ নেই" }
            h.time.text = runCatching {
                val date = parse(item.updated_at) ?: return@runCatching ""
                SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
            }.getOrDefault("")
            h.dot.visibility = if (item.unread_for_admin) View.VISIBLE else View.INVISIBLE
            h.itemView.setOnClickListener { click(item) }
        }
        class Holder(v: View, val avatar: TextView, val name: TextView, val time: TextView,
                     val preview: TextView, val dot: TextView) : RecyclerView.ViewHolder(v)
    }

    private class MessageAdapter(private val context: Context, private val openAttachment: (String) -> Unit, private val onMessageAction: (ChatMessage) -> Unit) : RecyclerView.Adapter<MessageAdapter.Holder>() {
        private val rows = mutableListOf<ChatMessage>()
        private fun dp(v: Int) = (v * context.resources.displayMetrics.density).toInt()
        fun submit(items: List<ChatMessage>) { rows.clear(); rows.addAll(items); notifyDataSetChanged() }
        override fun getItemCount() = rows.size
        override fun onCreateViewHolder(parent: ViewGroup, type: Int): Holder {
            val outer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(3), 0, dp(3)) }
            val bubble = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; setPadding(dp(11), dp(7), dp(9), dp(5))
                background = GradientDrawable().apply { cornerRadius = dp(13).toFloat() }
            }
            val body = TextView(context).apply { textSize = 14f; setTextColor(Color.rgb(28,39,45)); setLineSpacing(dp(1).toFloat(), 1f) }
            val meta = TextView(context).apply { textSize = 9f; gravity = Gravity.END; setTextColor(Color.rgb(105,123,130)) }
            bubble.addView(body); bubble.addView(meta)
            outer.addView(bubble, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.START; marginEnd = dp(44) })
            return Holder(outer, bubble, body, meta)
        }
        override fun onBindViewHolder(h: Holder, p: Int) {
            val msg = rows[p]; val mine = msg.sender_id == "admin"
            (h.bubble.background as GradientDrawable).setColor(if (mine) Color.rgb(220,248,198) else Color.WHITE)
            h.body.text = if (msg.deleted_at.isNotBlank()) "🚫 এই মেসেজটি মুছে ফেলা হয়েছে" else if (msg.attachment_path.isNotBlank()) {
                when (msg.message_type) {
                    "image" -> "📷 ছবি খুলুন"
                    "video" -> "🎬 ভিডিও খুলুন"
                    "audio", "voice" -> "🎵 অডিও শুনুন"
                    else -> "📎 " + msg.attachment_name.ifBlank { "ডকুমেন্ট" }
                }
            } else msg.text
            h.body.setOnClickListener {
                if (msg.deleted_at.isBlank() && msg.attachment_path.isNotBlank()) openAttachment(msg.attachment_path)
            }
            h.meta.text = (if (msg.is_starred) "⭐ " else "") + (parse(msg.timestamp)?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(it) } ?: "") +
                if (mine) if (msg.read_at.isNotBlank()) "  ✓✓" else "  ✓" else ""
            h.meta.setTextColor(if (mine && msg.read_at.isNotBlank()) Color.rgb(34, 151, 208) else Color.rgb(105,123,130))
            (h.bubble.layoutParams as LinearLayout.LayoutParams).also {
                it.gravity = if (mine) Gravity.END else Gravity.START
                it.marginStart = if (mine) dp(48) else 0
                it.marginEnd = if (mine) 0 else dp(48)
                h.bubble.layoutParams = it
            }
            h.itemView.setOnLongClickListener {
                onMessageAction(msg)
                true
            }
        }
        class Holder(v: View, val bubble: LinearLayout, val body: TextView, val meta: TextView) : RecyclerView.ViewHolder(v)
    }

    companion object {
        private fun parse(raw: String): Date? {
            val normalized = raw.replace("Z", "+0000")
            val formats = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSZ", "yyyy-MM-dd'T'HH:mm:ssZ", "yyyy-MM-dd HH:mm:ss")
            return formats.firstNotNullOfOrNull { pattern ->
                runCatching { SimpleDateFormat(pattern, Locale.US).parse(normalized) }.getOrNull()
            }
        }
    }
}
