package com.rimail.app

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** تطبيق من تطبيقات Rimail: الاسم، وصف قصير، رابط */
data class RimailApp(val name: String, val desc: String, val url: String)

/** أضف روابط تطبيقاتك هنا (سطر لكل تطبيق) */
val RIMAIL_APPS: List<RimailApp> = listOf(
    RimailApp("تقويم Rimail", "مواعيد وتذكيرات مع تقويم هجري وميلادي", "https://github.com/almsharbash/rimail/releases/download/latest/RimailCalendar.apk"),
    RimailApp("كلمات | Kalimat", "منصة عربية لمشاركة القصص والأفكار والحوار", "https://almsharbash.github.io/gogo1982/"),
    RimailApp("LMLM", "", "https://almsharbash.github.io/Lmlm/")
)

@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val ver = try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("حول Rimail") },
        text = {
            Column {
                Text("Rimail" + if (ver.isNotBlank()) "  —  $ver" else "", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                Text("صُمم Rimail ليمنحك تجربة مراسلة سريعة وواضحة بعيداً عن التعقيد، مع تركيز كامل على سهولة الاستخدام والخصوصية.", fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                Text("للتواصل والاستفسارات:", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                listOf("kalimat@rimail.app", "kalimat2026go@gmail.com").forEach { m ->
                    Text(m, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp).clickable {
                        try { ctx.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$m"))) } catch (e: Exception) { }
                    })
                }
                Spacer(Modifier.height(14.dp))
                Text("المطوّر: Yasser-ALhussen", fontSize = 14.sp)
                Spacer(Modifier.height(10.dp))
                Text("© 2026 Rimail", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

@Composable
fun RimailAppsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تطبيقات Rimail") },
        text = {
            Column {
                if (RIMAIL_APPS.isEmpty()) Text("ستظهر هنا تطبيقاتنا قريباً.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                RIMAIL_APPS.forEach { a ->
                    Column(Modifier.fillMaxWidth().clickable {
                        try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(a.url))) } catch (e: Exception) { }
                    }.padding(vertical = 10.dp)) {
                        Text(a.name, fontWeight = FontWeight.Bold)
                        if (a.desc.isNotBlank()) Text(a.desc, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("فتح الرابط", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    HorizontalDivider()
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}
