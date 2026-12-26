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
val RIMAIL_APPS: List<RimailApp> = listOf<RimailApp>(
)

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
