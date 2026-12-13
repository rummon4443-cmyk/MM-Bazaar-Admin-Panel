package com.mmbazaar.admin.data.remote

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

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

    private val prefs = context.applicationContext.getSharedPreferences("mm_sb_prefs", Context.MODE_PRIVATE)
    private val cachePrefs = context.applicationContext.getSharedPreferences("mm_sb_cache", Context.MODE_PRIVATE)
    private val http = OkHttpClient.Builder().connectTimeout(25, TimeUnit.SECONDS).readTimeout(35, TimeUnit.SECONDS).build()
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null

    val currentUserId: String? get() = prefs.getString("uid", null)
    val currentUserEmail: String? get() = prefs.getString("email", null)
    private val accessToken: String? get() = prefs.getString("access_token", null)

    fun saveCache(key: String, rawJson: String) { cachePrefs.edit().putString(key, rawJson).apply() }
    fun readCache(key: String): String? = cachePrefs.getString(key, null)

    suspend fun signIn(email: String, pass: String): Pair<String, String> = withContext(Dispatchers.IO) {
        val payload = buildJsonObject { put("email", email); put("password", pass) }.toString()
        val req = Request.Builder().url("$SUPABASE_URL/auth/v1/token?grant_type=password")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMedia)).build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: "{}"
            val obj = json.parseToJsonElement(body).jsonObject
            if (!res.isSuccessful) throw Exception(extractErr(obj, "লগইন ব্যর্থ"))
            val access = obj["access_token"]?.jsonPrimitive?.content ?: throw Exception("টোকেন পাওয়া যায়নি")
            val refresh = obj["refresh_token"]?.jsonPrimitive?.content.orEmpty()
            val expIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
            val userObj = obj["user"]?.jsonObject
            val uid = userObj?.get("id")?.jsonPrimitive?.content ?: throw Exception("UID পাওয়া যায়নি")
            val mail = userObj["email"]?.jsonPrimitive?.contentOrNull ?: email
            prefs.edit()
                .putString("access_token", access).putString("refresh_token", refresh)
                .putString("uid", uid).putString("email", mail)
                .putLong("expires_at", (System.currentTimeMillis() / 1000L) + expIn).apply()
            uid to mail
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
        disconnectRealtime()
        val tok = accessToken
        if (!tok.isNullOrBlank()) {
            runCatching {
                http.newCall(Request.Builder().url("$SUPABASE_URL/auth/v1/logout")
                    .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok")
                    .post("".toRequestBody(jsonMedia)).build()).execute().close()
            }
        }
        prefs.edit().clear().apply()
    }

    private fun ensureValidTokenSync(): String {
        val tok = accessToken ?: return SUPABASE_KEY
        val exp = prefs.getLong("expires_at", 0L)
        if ((System.currentTimeMillis() / 1000L) < (exp - 60L)) return tok
        val ref = prefs.getString("refresh_token", null) ?: return tok
        return runCatching {
            val payload = buildJsonObject { put("refresh_token", ref) }.toString()
            val req = Request.Builder().url("$SUPABASE_URL/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", SUPABASE_KEY).addHeader("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMedia)).build()
            http.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@runCatching tok
                val obj = json.parseToJsonElement(res.body?.string() ?: "{}").jsonObject
                val newAcc = obj["access_token"]?.jsonPrimitive?.content ?: return@runCatching tok
                val newRef = obj["refresh_token"]?.jsonPrimitive?.content ?: ref
                val expIn = obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600L
                prefs.edit().putString("access_token", newAcc).putString("refresh_token", newRef)
                    .putLong("expires_at", (System.currentTimeMillis() / 1000L) + expIn).apply()
                newAcc
            }
        }.getOrDefault(tok)
    }

    suspend fun get(path: String, range: String? = null): String = withContext(Dispatchers.IO) {
        val tok = ensureValidTokenSync()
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

    suspend fun post(path: String, jsonBody: String, upsert: Boolean = false, returnRepresentation: Boolean = true): String = withContext(Dispatchers.IO) {
        val tok = ensureValidTokenSync()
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
        val tok = ensureValidTokenSync()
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
        val tok = ensureValidTokenSync()
        val req = Request.Builder().url("$SUPABASE_URL/rest/v1/$path")
            .addHeader("apikey", SUPABASE_KEY).addHeader("Authorization", "Bearer $tok").delete().build()
        http.newCall(req).execute().use { res ->
            val body = res.body?.string() ?: ""
            if (!res.isSuccessful) throw Exception(parseRestErr(body))
        }
    }

    suspend fun rpc(fnName: String, paramsJson: String): String = withContext(Dispatchers.IO) {
        val tok = ensureValidTokenSync()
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
        val tok = ensureValidTokenSync()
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

    fun connectRealtime(scope: CoroutineScope, onTableEvent: (String) -> Unit) {
        disconnectRealtime()
        val wsUrl = SUPABASE_URL.replace("https://", "wss://") + "/realtime/v1/websocket?apikey=$SUPABASE_KEY&vsn=1.0.0"
        val req = Request.Builder().url(wsUrl).build()
        webSocket = http.newWebSocket(req, object : WebSocketListener() {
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
                        accessToken?.let { put("access_token", it) }
                    })
                    put("ref", "1")
                }.toString()
                ws.send(joinMsg)
                heartbeatJob?.cancel()
                heartbeatJob = scope.launch(Dispatchers.IO) {
                    var ref = 2
                    while (isActive) {
                        delay(25_000)
                        ws.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${ref++}"}""")
                    }
                }
            }

            override fun onMessage(ws: WebSocket, text: String) {
                runCatching {
                    val obj = json.parseToJsonElement(text).jsonObject
                    if (obj["event"]?.jsonPrimitive?.contentOrNull == "postgres_changes") {
                        val table = obj["payload"]?.jsonObject?.get("data")?.jsonObject?.get("table")?.jsonPrimitive?.contentOrNull
                        if (!table.isNullOrBlank()) {
                            RealtimeTableEvents.publish(table)
                            onTableEvent(table)
                        }
                    }
                }
            }
        })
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
