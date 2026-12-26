package com.rimail.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** بريد التواصل الظاهر في السياسة؛ اتركه فارغاً لإخفاء السطر */
const val PRIVACY_CONTACT = "kalimat@rimail.app \u0623\u0648 kalimat2026go@gmail.com"

private val PRIVACY: List<Pair<String, String>> = listOf(
    "مقدمة" to "تحترم Rimail خصوصيتك وتلتزم بحماية معلوماتك. توضح هذه السياسة ما نجمعه عنك، ولماذا، وما الخيارات التي تملكها. باستخدامك Rimail فأنت توافق على ما ورد فيها.",
    "المعلومات التي نجمعها" to "• بيانات الحساب: الاسم الأول والأخير، واسم المستخدم الذي يشكّل عنوان بريدك في Rimail، وبريد استعادة الحساب إن أضفته.\n• كلمة المرور: تُحفظ بصورة محمية ولا يستطيع أحد، بمن فيهم فريقنا، الاطلاع عليها.\n• الدخول عبر Google: إن اخترت ذلك نستلم اسمك وبريدك بموافقتك، لإنشاء حسابك وربطه فقط.\n• المراسلات: نصوص الرسائل والمرفقات والمسودات التي ترسلها وتستقبلها.\n• الملف الشخصي (اختياري): الصورة الشخصية والنبذة والتوقيع والرد التلقائي.\n• تنظيم بريدك: جهات الاتصال والتصنيفات والمرشّحات وقائمة المحظورين.\n• الإشعارات: معلومات بسيطة عن جهازك تلزم لإيصال تنبيه الرسائل الجديدة إليك.",
    "كيف نستخدم معلوماتك" to "نستخدم معلوماتك لتقديم الخدمة فقط:\n• إرسال رسائلك واستقبالها وحفظها في حسابك.\n• إرسال إشعارات بالرسائل الجديدة.\n• حماية حسابك ومنع إساءة الاستخدام والاحتيال.\n• مساعدتك على استعادة حسابك عند نسيان كلمة المرور.\n• تحسين التطبيق وإصلاح الأخطاء.\n\nلا نقرأ رسائلك لأغراض إعلانية، ولا نعرض إعلانات مبنية على محتوى بريدك، ولا نبيع بياناتك لأي جهة.",
    "المشاركة والإفصاح" to "لا نبيع معلوماتك ولا نؤجّرها. تصل رسائلك إلى الأشخاص الذين ترسلها إليهم فقط. وقد نفصح عن معلومات محددة في حالتين:\n• إذا طلبت جهة قانونية مختصة ذلك وفق القانون.\n• لحماية المستخدمين من احتيال أو إساءة خطيرة.\n\nقد نستعين بجهات تساعدنا في تشغيل الخدمة، وهي تلتزم بحماية المعلومات واستخدامها لهذا الغرض فقط.",
    "الإبلاغ والإشراف" to "يمكنك الإبلاغ عن أي رسالة مسيئة أو مزعجة من داخل التطبيق، ويمكنك حظر أي مرسل. يطّلع المشرف على نص الرسالة المُبلَّغ عنها فقط، ولا يقرأ بقية بريدك.\n\nقد يتخذ المشرف إجراءً بحق المخالفين، مثل التحذير أو إيقاف الحساب، وقد يرسل إلى المستخدمين إعلانات رسمية من فريق Rimail.",
    "حقوقك والاحتفاظ والحذف" to "• تستطيع في أي وقت تعديل اسمك وصورتك ونبذتك وتوقيعك وبريد الاستعادة وكلمة مرورك من الإعدادات.\n• تستطيع حذف أي رسالة من حسابك.\n• نحتفظ ببياناتك ما دام حسابك قائماً.\n• عند اختيار «حذف الحساب نهائياً» من الإعدادات تُحذف رسائلك وملفاتك وبيانات حسابك ولا يمكن التراجع عن ذلك.\n\nملاحظتان: الرسائل التي وصلت إلى مستخدمين آخرين تبقى في صناديقهم بعد حذف حسابك. وقد نحتفظ بنسخة من الرسائل التي أُبلغ عنها للمدة اللازمة لمعالجة المخالفة.",
    "الأطفال" to "Rimail غير موجّه للأطفال دون سن 13، ولا نجمع معلوماتهم عن علم. إن علمت أن طفلاً أنشأ حساباً فتواصل معنا لنحذفه.",
    "التغييرات" to "قد نحدّث هذه السياسة من حين لآخر. استمرارك في استخدام التطبيق بعد التحديث يعني موافقتك عليه."
)

@Composable
fun PrivacyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("سياسة الخصوصية") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                PRIVACY.forEach { (h, b) ->
                    Text(h, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(b, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(14.dp))
                }
                if (PRIVACY_CONTACT.isNotBlank()) {
                    Text("التواصل", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("لأي سؤال يتعلق بخصوصيتك راسلنا على: $PRIVACY_CONTACT", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
