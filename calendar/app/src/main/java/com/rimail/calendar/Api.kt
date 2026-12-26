package com.rimail.calendar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class ApiException(message: String, val code: Int) : Exception(message)

const val BASE = "https://rimail-api.non1975-com.workers.dev"

object Api {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    /** كلمة المرور لا تُرسل أبداً: تُشتق منها بصمة بنفس طريقة تطبيق Rimail */
    suspend fun authHash(handle: String, password: String): String = withContext(Dispatchers.Default) {
        val spec = PBEKeySpec(password.toCharArray(), ("rimail:" + handle.lowercase()).toByteArray(), 120000, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        key.joinToString("") { "%02x".format(it) }
    }

    suspend fun post(path: String, json: JSONObject, token: String? = null): JSONObject = withContext(Dispatchers.IO) {
        try {
            val b = Request.Builder().url(BASE + path).post(json.toString().toRequestBody(JSON))
            if (token != null) b.header("Authorization", "Bearer $token")
            client.newCall(b.build()).execute().use { r ->
                val text = r.body?.string().orEmpty()
                val obj = try { JSONObject(text) } catch (e: Exception) { JSONObject() }
                if (!r.isSuccessful) throw ApiException(obj.optString("error", "خطأ ${r.code}"), r.code)
                obj
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException("لا يوجد اتصال بالإنترنت", 0)
        }
    }
}
