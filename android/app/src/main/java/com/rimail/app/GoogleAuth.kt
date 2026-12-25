package com.rimail.app

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/** تسجيل الدخول بحساب Google عبر مدير بيانات الاعتماد (Credential Manager) */
object GoogleAuth {
    /** معرّف عميل الويب يولّده ملف google-services.json؛ إن لم يوجد الملف يكون المعرّف فارغاً */
    fun webClientId(ctx: Context): String {
        val id = ctx.resources.getIdentifier("default_web_client_id", "string", ctx.packageName)
        return if (id == 0) "" else ctx.getString(id)
    }

    /** يعيد رمز الهوية أو رسالة خطأ بالعربية (نص فارغ يعني أن المستخدم ألغى العملية) */
    suspend fun idToken(ctx: Context): Pair<String?, String> {
        val cid = webClientId(ctx)
        if (cid.isEmpty()) return null to "تسجيل Google غير مُفعّل في هذه النسخة بعد (ينقص ملف google-services.json)"
        return try {
            val option = GetSignInWithGoogleOption.Builder(cid).build()
            val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val res = CredentialManager.create(ctx).getCredential(ctx, req)
            val cred = res.credential
            if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(cred.data).idToken to ""
            } else null to "تعذّر قراءة حساب Google"
        } catch (e: GetCredentialCancellationException) {
            null to ""
        } catch (e: NoCredentialException) {
            null to "لا يوجد حساب Google على هذا الجهاز. أضف حساباً من إعدادات الهاتف ثم أعد المحاولة."
        } catch (e: Exception) {
            null to "تعذّر تسجيل الدخول عبر Google: " + (e.message ?: "")
        }
    }
}
