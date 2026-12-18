package com.mmbazaar.admin.data.remote

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Stores Supabase credentials encrypted with an AES-GCM key held by Android Keystore.
 * Legacy plaintext session values are migrated once and removed.
 */
private class SecureSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("mm_sb_prefs", Context.MODE_PRIVATE)
    private val keyAlias = "mm_bazaar_supabase_session_v1"
    private val legacyKeys = arrayOf("access_token", "refresh_token", "uid", "email", "expires_at")
    // Keep the decrypted session only for this process lifetime. Persistent storage
    // remains AES-GCM encrypted; this avoids repeating Android Keystore work per field read.
    private var cachedSession: JSONObject? = null

    @Synchronized
    fun getString(name: String): String? = readSession().optString(name).takeIf { it.isNotEmpty() }

    @Synchronized
    fun getLong(name: String, fallback: Long = 0L): Long =
        readSession().optLong(name, fallback)

    @Synchronized
    fun saveSession(
        accessToken: String,
        refreshToken: String,
        uid: String,
        email: String,
        expiresAt: Long
    ) {
        val session = JSONObject()
            .put("access_token", accessToken)
            .put("refresh_token", refreshToken)
            .put("uid", uid)
            .put("email", email)
            .put("expires_at", expiresAt)
        writeSession(session)
        cachedSession = session
    }

    @Synchronized
    fun clear() {
        val editor = prefs.edit().remove("encrypted_session")
        legacyKeys.forEach { editor.remove(it) }
        editor.commit()
        cachedSession = JSONObject()
    }

    private fun readSession(): JSONObject {
        cachedSession?.let { return it }
        val encrypted = prefs.getString("encrypted_session", null)
        if (encrypted.isNullOrBlank()) {
            val legacy = JSONObject()
            legacyKeys.forEach { key ->
                if (key == "expires_at") {
                    if (prefs.contains(key)) legacy.put(key, prefs.getLong(key, 0L))
                } else {
                    prefs.getString(key, null)?.let { legacy.put(key, it) }
                }
            }
            if (legacy.length() > 0) {
                writeSession(legacy)
                val editor = prefs.edit()
                legacyKeys.forEach { editor.remove(it) }
                editor.commit()
            }
            cachedSession = legacy
            return legacy
        }

        return try {
            val packed = Base64.decode(encrypted, Base64.NO_WRAP)
            require(packed.size > 12) { "Invalid encrypted session" }
            val iv = packed.copyOfRange(0, 12)
            val ciphertext = packed.copyOfRange(12, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8)).also {
                cachedSession = it
            }
        } catch (_: Exception) {
            clear()
            JSONObject()
        }
    }

    private fun writeSession(session: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(session.toString().toByteArray(Charsets.UTF_8))
        val packed = ByteBuffer.allocate(cipher.iv.size + ciphertext.size)
            .put(cipher.iv)
            .put(ciphertext)
            .array()
        check(prefs.edit().putString("encrypted_session", Base64.encodeToString(packed, Base64.NO_WRAP)).commit()) {
            "Could not persist encrypted session"
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existingKey = runCatching {
            keyStore.getKey(keyAlias, null) as? SecretKey
        }.getOrNull()
        if (existingKey != null) return existingKey

        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

interface SupabaseClientProvider {
    val supabaseClient: SupabaseClient
}

class SupabaseClient(context: Context) {
    companion object {
        const val SUPABASE_URL = "https://xayxwilczioscmldqxxj.supabase.co"
        const val SUPABASE_KEY = "sb_publishable_piXc0n81QxyGhd-N2VPpvg_47MLQX41"
    }

    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    private val sessionStore = SecureSessionStore(context)
    private val cachePrefs = context.applicationContext.getSharedPreferences("mm_sb_cache", Context.MODE_PRIVATE)
    private val refreshMutex = Mutex()
    // Bound normal API calls so a dead/very slow connection cannot hold screens
    // indefinitely. Long-running Edge Functions use their dedicated extended client below.
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null

    val currentUserId: String? get() = sessionStore.getString("uid")
    val currentUserEmail: String? get() = sessionStore.getString("email")
    private val accessToken: String? get() = sessionStore.getString("access_token")
    private val refreshToken: String? get() = sessionStore.getString("refresh_token")

    fun saveCache(key: String, rawJson: String) { cachePrefs.edit().putString(key, rawJson).apply() }
    fun readCache(key: String): String? = cachePrefs.getString(key, null)

    suspend fun signIn(email: String, pass: String): Pair<String, String> = withContext(Dispatchers.IO) {
        refreshMutex.withLock {
            val payload = buildJsonObject { put("email", email); put("password", pass) }.toString()
        val req = Request.Builder().url("$SUPABASE_URL/auth/v1/token?grant_type=password")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMedia)).build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: "{}"
            val obj = json.parseToJsonElement(body).jsonObject
            if (!res.isSuccessful) throw Exception(extractErr(obj, "লগইন ব্যর্থ"))
            val access = obj["access_token"]?.jsonPrimitive?.content ?: throw Exception("টোকেন পাওয়া যায়নি")
            val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: throw Exception("রিফ্রেশ টোকেন পাওয়া যায়নি")
            val expIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            val userObj = obj["user"]?.jsonObject
            val uid = userObj?.get("id")?.jsonPrimitive?.content ?: throw Exception("UID পাওয়া যায়নি")
            val mail = userObj["email"]?.jsonPrimitive?.contentOrNull ?: email
            sessionStore.saveSession(
                accessToken = access,
                refreshToken = refresh,
                uid = uid,
                email = mail,
                expiresAt = (System.currentTimeMillis() / 1000L) + expIn
            )
                uid to mail
            }
        }
    }

    suspend fun signUpSecondary(email: String, pass: String, name: String): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("email", email); put("password", pass)
            put("data", buildJsonObject { put("name", name) })
        }.toString()
        val req = Request.Builder().url("$SUPABASE_URL/auth/v1/signup")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMedia)).build()
        http.newCall(req).execute().use { res ->
            val obj = json.parseToJsonElement(res.body?.string() ?: "{}").jsonObject
            if (res.isSuccessful) {
                return@withContext obj["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content
                    ?: obj["id"]?.jsonPrimitive?.content ?: throw Exception("UID পাওয়া যায়নি")
            }
            val signInReq = Request.Builder().url("$SUPABASE_URL/auth/v1/token?grant_type=password")
                .addHeader("apikey", SUPABASE_KEY).addHeader("Content-Type", "application/json")
                .post(buildJsonObject { put("email", email); put("password", pass) }.toString().toRequestBody(jsonMedia)).build()
            http.newCall(signInReq).execute().use { r2 ->
                val o2 = json.parseToJsonElement(r2.body?.string() ?: "{}").jsonObject
                if (!r2.isSuccessful) throw Exception(extractErr(o2, extractErr(obj, "স্টাফ তৈরি ব্যর্থ")))
                o2["user"]?.jsonObject?.get("id")?.jsonPrimitive?.content ?: throw Exception("UID পাওয়া যায়নি")
            }
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        refreshMutex.withLock {
            disconnectRealtime()
            val tok = accessToken
            if (!tok.isNullOrBlank()) {
                runCatching {
                    http.newCall(Request.Builder().url("$SUPABASE_URL/auth/v1/logout")
                        .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok")
                        .post("".toRequestBody(jsonMedia)).build()).execute().close()
                }
            }
            sessionStore.clear()
        }
    }

    private suspend fun ensureValidToken(): String = refreshMutex.withLock {
        val token = accessToken?.takeIf { it.isNotBlank() } ?: run {
            sessionStore.clear()
            throw IllegalStateException("লগইন সেশন পাওয়া যায়নি")
        }
        val refresh = refreshToken?.takeIf { it.isNotBlank() } ?: run {
            sessionStore.clear()
            throw IllegalStateException("সেশন অসম্পূর্ণ। আবার লগইন করুন")
        }
        if (currentUserId.isNullOrBlank()) {
            sessionStore.clear()
            throw IllegalStateException("সেশন পরিচয় পাওয়া যায়নি। আবার লগইন করুন")
        }

        val expiresAt = sessionStore.getLong("expires_at")
        val now = System.currentTimeMillis() / 1000L
        if (now < expiresAt - 60L) return@withLock token

        val payload = buildJsonObject { put("refresh_token", refresh) }.toString()
        val request = Request.Builder()
            .url("$SUPABASE_URL/auth/v1/token?grant_type=refresh_token")
            .addHeader("apikey", SUPABASE_KEY)
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMedia))
            .build()

        http.newCall(request).execute().use { response ->
            val body = response.body?.string() ?: "{}"
            if (!response.isSuccessful) {
                if (response.code == 400 || response.code == 401 || response.code == 403) {
                    sessionStore.clear()
                    throw IllegalStateException("সেশন মেয়াদ শেষ। আবার লগইন করুন")
                }
                throw IllegalStateException("সেশন রিফ্রেশ করা যায়নি (HTTP ${response.code})")
            }

            val obj = json.parseToJsonElement(body).jsonObject
            val newAccess = obj["access_token"]?.jsonPrimitive?.contentOrNull
                ?: throw IllegalStateException("রিফ্রেশ সার্ভার থেকে বৈধ টোকেন পাওয়া যায়নি")
            val newRefresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it.isNotBlank() }
                ?: run {
                    sessionStore.clear()
                    throw IllegalStateException("রিফ্রেশ টোকেন নবায়ন করা যায়নি। আবার লগইন করুন")
                }
            val expiresIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            val uid = currentUserId ?: run {
                sessionStore.clear()
                throw IllegalStateException("সেশন পরিচয় পাওয়া যায়নি। আবার লগইন করুন")
            }
            sessionStore.saveSession(
                accessToken = newAccess,
                refreshToken = newRefresh,
                uid = uid,
                email = currentUserEmail.orEmpty(),
                expiresAt = (System.currentTimeMillis() / 1000L) + expiresIn
            )
            newAccess
        }
    }

    suspend fun get(path: String, range: String? = null): String = withContext(Dispatchers.IO) {
        val tok = ensureValidToken()
        val builder = Request.Builder().url("$SUPABASE_URL/rest/v1/$path")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok")
        if (range != null) builder.addHeader("Range", range)
        val req = builder.get().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: "[]"
            if (!res.isSuccessful) throw Exception(parseRestErr(body))
            body
        }
    }

    suspend fun uploadChatAttachment(chatId: String, fileName: String, mimeType: String, bytes: ByteArray): String =
        withContext(Dispatchers.IO) {
            require(bytes.isNotEmpty() && bytes.size <= 25 * 1024 * 1024) { "ফাইল সর্বোচ্চ ২৫ MB হতে পারবে" }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "attachment" }
            val path = "$chatId/${java.util.UUID.randomUUID()}-$safeName"
            val encoded = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
            val token = ensureValidToken()
            val request = Request.Builder().url("$SUPABASE_URL/storage/v1/object/chat-attachments/$encoded")
                .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", mimeType.ifBlank { "application/octet-stream" })
                .addHeader("x-upsert", "false")
                .post(bytes.toRequestBody((mimeType.ifBlank { "application/octet-stream" }).toMediaType()))
                .build()
            http.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw Exception("চ্যাট ফাইল আপলোড হয়নি: HTTP ${response.code}")
            }
            path
        }

    suspend fun createChatAttachmentSignedUrl(path: String): String = withContext(Dispatchers.IO) {
        val encoded = path.split("/").joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        val token = ensureValidToken()
        val request = Request.Builder().url("$SUPABASE_URL/storage/v1/object/sign/chat-attachments/$encoded")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $token")
            .addHeader("Content-Type", "application/json")
            .post(buildJsonObject { put("expiresIn", 3600) }.toString().toRequestBody(jsonMedia))
            .build()
        http.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw Exception("ফাইল লিংক তৈরি হয়নি")
            val signed = Json.parseToJsonElement(body).jsonObject["signedURL"]?.jsonPrimitive?.content
                ?: throw Exception("ফাইল লিংক পাওয়া যায়নি")
            if (signed.startsWith("http")) signed else "$SUPABASE_URL/storage/v1$signed"
        }
    }

    suspend fun post(path: String, jsonBody: String, upsert: Boolean = false, returnRepresentation: Boolean = true): String = withContext(Dispatchers.IO) {
        val tok = ensureValidToken()
        val returnMode = if (returnRepresentation) "return=representation" else "return=minimal"
        val prefer = if (upsert) "resolution=merge-duplicates,$returnMode" else returnMode
        val req = Request.Builder().url("$SUPABASE_URL/rest/v1/$path")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok")
            .addHeader("Prefer", prefer).post(jsonBody.toRequestBody(jsonMedia)).build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: "[]"
            if (!res.isSuccessful) throw Exception(parseRestErr(body))
            body
        }
    }

    suspend fun patch(path: String, jsonBody: String, returnRepresentation: Boolean = true): String = withContext(Dispatchers.IO) {
        val tok = ensureValidToken()
        val req = Request.Builder().url("$SUPABASE_URL/rest/v1/$path")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok")
            .addHeader("Prefer", if (returnRepresentation) "return=representation" else "return=minimal").patch(jsonBody.toRequestBody(jsonMedia)).build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: "[]"
            if (!res.isSuccessful) throw Exception(parseRestErr(body))
            body
        }
    }

    suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        val tok = ensureValidToken()
        val req = Request.Builder().url("$SUPABASE_URL/rest/v1/$path")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok").delete().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: ""
            if (!res.isSuccessful) throw Exception(parseRestErr(body))
        }
    }

    suspend fun rpc(fnName: String, paramsJson: String): String = withContext(Dispatchers.IO) {
        val tok = ensureValidToken()
        val req = Request.Builder().url("$SUPABASE_URL/rest/v1/rpc/$fnName")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok")
            .post(paramsJson.toRequestBody(jsonMedia)).build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: ""
            if (!res.isSuccessful) throw Exception(parseRestErr(body))
            body
        }
    }

    suspend fun invokeFunction(name: String, jsonBody: String): String = withContext(Dispatchers.IO) {
        val tok = ensureValidToken()
        val longHttp = http.newBuilder()
            .readTimeout(120, TimeUnit.SECONDS)
            .callTimeout(140, TimeUnit.SECONDS)
            .build()
        val req = Request.Builder().url("$SUPABASE_URL/functions/v1/$name")
            .addHeader("apikey", SUPABASE_KEY)
            .addHeader("Authorization", "Bearer $tok")
            .addHeader("Content-Type", "application/json")
            .post(jsonBody.toRequestBody(jsonMedia))
            .build()
        longHttp.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: "{}"
            if (!res.isSuccessful) {
                val message = runCatching {
                    json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.contentOrNull
                        ?: json.parseToJsonElement(body).jsonObject["message"]?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                throw Exception(message ?: "AI category audit failed: HTTP ${res.code}")
            }
            body
        }
    }

    suspend fun connectRealtime(
        scope: CoroutineScope,
        onTableEvent: (String) -> Unit,
        onConnectionState: (Boolean) -> Unit = {}
    ) {
        disconnectRealtime()
        val sessionToken = withContext(Dispatchers.IO) { ensureValidToken() }
        val wsUrl = SUPABASE_URL.replace("https://", "wss://") + "/realtime/v1/websocket?apikey=$SUPABASE_KEY&vsn=1.0.0"
        val req = Request.Builder().url(wsUrl).build()
        val disconnected = CompletableDeferred<Unit>()
        val socket = http.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                val joinMsg = buildJsonObject {
                    put("topic", "realtime:public")
                    put("event", "phx_join")
                    put("payload", buildJsonObject {
                        put("config", buildJsonObject {
                            put("postgres_changes", buildJsonArray {
                                add(buildJsonObject { put("event", "*"); put("schema", "public") })
                            })
                        })
                        put("access_token", sessionToken)
                    })
                    put("ref", "1")
                }.toString()
                ws.send(joinMsg)
                heartbeatJob?.cancel()
                heartbeatJob = scope.launch(Dispatchers.IO) {
                    var ref = 2
                    var lastToken = sessionToken
                    while (isActive) {
                        delay(25_000)
                        val latestToken = runCatching { ensureValidToken() }.getOrElse {
                            ws.close(4001, "authentication expired")
                            return@launch
                        }
                        if (latestToken != lastToken) {
                            ws.send(
                                buildJsonObject {
                                    put("topic", "realtime:public")
                                    put("event", "access_token")
                                    put("payload", buildJsonObject { put("access_token", latestToken) })
                                    put("ref", ref.toString())
                                }.toString()
                            )
                            lastToken = latestToken
                            ref++
                        }
                        ws.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${ref++}"}""")
                    }
                }
            }

            override fun onMessage(ws: WebSocket, text: String) {
                runCatching {
                    val obj = json.parseToJsonElement(text).jsonObject
                    val event = obj["event"]?.jsonPrimitive?.contentOrNull
                    if (event == "phx_reply" && obj["ref"]?.jsonPrimitive?.contentOrNull == "1") {
                        val payload = obj["payload"]?.jsonObject
                        val status = payload?.get("status")?.jsonPrimitive?.contentOrNull
                        if (status == "ok") {
                            // The socket is considered connected only after Supabase confirms
                            // the postgres_changes subscription, not merely after TCP/WebSocket open.
                            onConnectionState(true)
                            // Reconcile state after reconnect so changes made while offline are
                            // recovered from the authoritative REST endpoints.
                            listOf(
                                "orders", "products", "categories", "suppliers", "users", "chats",
                                "expenses", "supplier_cod_settlements", "supplier_remittances",
                                "supplier_settlement_adjustments", "own_inventory_purchases",
                                "own_inventory_adjustments", "settings"
                            ).forEach(RealtimeTableEvents::publish)
                        } else if (status == "error") {
                            val reason = payload["response"]?.toString() ?: "Realtime subscription rejected"
                            onConnectionState(false)
                            disconnected.completeExceptionally(IllegalStateException(reason))
                            ws.close(4002, "subscription rejected")
                        }
                    } else if (event == "postgres_changes") {
                        val table = obj["payload"]?.jsonObject?.get("data")?.jsonObject?.get("table")?.jsonPrimitive?.contentOrNull
                        if (!table.isNullOrBlank()) {
                            RealtimeTableEvents.publish(table)
                            onTableEvent(table)
                        }
                    }
                }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                onConnectionState(false)
                disconnected.complete(Unit)
            }

            override fun onFailure(ws: WebSocket, error: Throwable, response: Response?) {
                onConnectionState(false)
                disconnected.completeExceptionally(error)
            }
        })
        webSocket = socket
        try {
            // Keep the caller's reconnect loop informed until this socket actually closes.
            disconnected.await()
        } finally {
            heartbeatJob?.cancel()
            if (webSocket === socket) {
                socket.cancel()
                webSocket = null
            }
        }
    }

    fun disconnectRealtime() {
        heartbeatJob?.cancel(); heartbeatJob = null
        webSocket?.close(1000, "closed"); webSocket = null
    }

    private fun extractErr(obj: JsonObject, fallback: String): String =
        obj["error_description"]?.jsonPrimitive?.contentOrNull
            ?: obj["msg"]?.jsonPrimitive?.contentOrNull
            ?: obj["message"]?.jsonPrimitive?.contentOrNull ?: fallback

    private fun parseRestErr(body: String): String = runCatching {
        val obj = json.parseToJsonElement(body).jsonObject
        obj["message"]?.jsonPrimitive?.contentOrNull ?: obj["hint"]?.jsonPrimitive?.contentOrNull ?: body
    }.getOrDefault(body)
}
