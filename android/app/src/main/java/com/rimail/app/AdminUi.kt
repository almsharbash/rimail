package com.rimail.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

private val REASONS = listOf(
    "spam" to "رسائل مزعجة",
    "scam" to "احتيال أو تصيّد",
    "abuse" to "إساءة أو تحرّش",
    "illegal" to "محتوى غير قانوني",
    "other" to "سبب آخر"
)

/** حوار إبلاغ المستخدم عن رسالة: ترسل الإدارة نسخة من هذه الرسالة فقط */
@Composable
fun ReportDialog(vm: MailVm, msgId: Long, senderName: String, onDismiss: () -> Unit) {
    var reason by remember { mutableStateOf("spam") }
    var block by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إبلاغ عن $senderName") },
        text = {
            Column {
                Text("سيرى المشرف نص هذه الرسالة فقط، ولن يطّلع على بقية بريدك.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                REASONS.forEach { (k, label) ->
                    Row(Modifier.fillMaxWidth().clickable { reason = k }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = reason == k, onClick = { reason = k })
                        Text(label)
                    }
                }
                Row(Modifier.fillMaxWidth().clickable { block = !block }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = block, onCheckedChange = { block = it })
                    Text("حظر المرسل أيضاً")
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.report(msgId, reason, block); onDismiss() }) { Text("إرسال البلاغ") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(vm: MailVm) {
    var tab by remember { mutableStateOf(0) }
    val titles = listOf("إحصائيات", "بلاغات", "مستخدمون", "إعلان")
    LaunchedEffect(Unit) { vm.adminLoadStats() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(title = { Text("لوحة المشرف") },
                navigationIcon = { IconButton(onClick = { vm.screen = Screen.Settings }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "رجوع") } })
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                titles.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
            }
            when (tab) {
                0 -> AdminStatsTab(vm)
                1 -> AdminReportsTab(vm)
                2 -> AdminUsersTab(vm)
                else -> AdminBroadcastTab(vm)
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
    HorizontalDivider()
}

@Composable
private fun AdminStatsTab(vm: MailVm) {
    val s = vm.adminStats
    if (s == null) { Text("جارٍ التحميل…", Modifier.padding(24.dp)); return }
    Column(Modifier.fillMaxSize()) {
        StatRow("عدد المستخدمين", s.optInt("users").toString() + " من " + s.optInt("maxUsers"))
        StatRow("مستخدمون جدد (7 أيام)", s.optInt("new7").toString())
        StatRow("نشطون (7 أيام)", s.optInt("active7").toString())
        StatRow("حسابات موقوفة", s.optInt("banned").toString())
        StatRow("إجمالي الرسائل", s.optInt("messages").toString())
        StatRow("رسائل مرسلة اليوم", s.optInt("today").toString())
        StatRow("التخزين المستخدم", fmtSize(s.optLong("bytes")))
        StatRow("بلاغات مفتوحة", s.optInt("reportsOpen").toString())
        StatRow("النطاق", "@" + s.optString("domain"))
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { vm.adminLoadStats() }, Modifier.padding(16.dp)) { Text("تحديث") }
    }
}

@Composable
private fun AdminReportsTab(vm: MailVm) {
    var done by remember { mutableStateOf(false) }
    var act by remember { mutableStateOf<Pair<JSONObject, String>?>(null) }
    var note by remember { mutableStateOf("") }
    LaunchedEffect(done) { vm.adminLoadReports(done) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!done) Button(onClick = { }) { Text("المفتوحة") } else OutlinedButton(onClick = { done = false }) { Text("المفتوحة") }
            if (done) Button(onClick = { }) { Text("المنتهية") } else OutlinedButton(onClick = { done = true }) { Text("المنتهية") }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            if (vm.adminReports.isEmpty()) item { Text(if (done) "لا بلاغات منتهية." else "لا توجد بلاغات مفتوحة 🎉", Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(vm.adminReports, key = { it.optLong("id") }) { r ->
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(r.optString("reported") + (if (r.optBoolean("banned")) "  (موقوف)" else if (!r.optBoolean("exists")) "  (محذوف)" else ""), fontWeight = FontWeight.Bold)
                    Text(r.optString("reason") + " — بلاغ من " + r.optString("reporter") + " — " + fmtTime(r.optLong("ts")) + " — مجموع بلاغاته: " + r.optInt("count"),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text(r.optString("subject"), fontWeight = FontWeight.Medium)
                    Text(r.optString("body"), maxLines = 8, fontSize = 13.sp)
                    if (done) Text("القرار: " + r.optString("note") + " (" + r.optString("by") + ")", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    else Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { note = ""; act = Pair(r, "dismiss") }) { Text("تجاهل") }
                        OutlinedButton(onClick = { note = ""; act = Pair(r, "warn") }) { Text("تحذير") }
                        Button(onClick = { note = ""; act = Pair(r, "ban") }) { Text("إيقاف") }
                    }
                }
                HorizontalDivider()
            }
        }
    }
    act?.let { (r, a) ->
        AlertDialog(
            onDismissRequest = { act = null },
            title = { Text(when (a) { "ban" -> "إيقاف " + r.optString("reported"); "warn" -> "تحذير " + r.optString("reported"); else -> "تجاهل البلاغ" }) },
            text = {
                Column {
                    if (a == "ban") Text("سيُسجَّل خروجه فوراً ولن يستطيع الدخول.", fontSize = 12.sp)
                    if (a == "warn") Text("تصله رسالة تحذير من Rimail Team.", fontSize = 12.sp)
                    OutlinedTextField(value = note, onValueChange = { note = it.take(200) }, label = { Text("ملاحظة (اختيارية)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            },
            confirmButton = { TextButton(onClick = { vm.adminReportAct(r.optLong("id"), a, note.trim(), done); act = null }) { Text("تأكيد") } },
            dismissButton = { TextButton(onClick = { act = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun AdminUsersTab(vm: MailVm) {
    var q by remember { mutableStateOf("") }
    var act by remember { mutableStateOf<Pair<JSONObject, String>?>(null) }
    var reason by remember { mutableStateOf("") }
    LaunchedEffect(q) { vm.adminLoadUsers(q) }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(value = q, onValueChange = { q = it }, label = { Text("بحث باسم المستخدم") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(12.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            items(vm.adminUsers, key = { it.optString("handle") }) { u ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.optString("name") + (if (u.optBoolean("admin")) "  ⭐ مشرف" else "") + (if (u.optBoolean("banned")) "  ⛔ موقوف" else ""), fontWeight = FontWeight.Bold)
                            Text(u.optString("handle") + "@" + (vm.adminStats?.optString("domain") ?: ""), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("انضم " + fmtTime(u.optLong("created")) + " — أرسل " + u.optInt("sent") + " — بلاغات ضده " + u.optInt("reports") +
                                (if (u.optLong("seen") > 0) " — آخر نشاط " + fmtTime(u.optLong("seen")) else ""), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (u.optBoolean("banned") && u.optString("reason").isNotBlank()) Text("السبب: " + u.optString("reason"), fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (!u.optBoolean("admin")) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (u.optBoolean("banned")) OutlinedButton(onClick = { reason = ""; act = Pair(u, "unban") }) { Text("رفع الإيقاف") }
                        else OutlinedButton(onClick = { reason = ""; act = Pair(u, "ban") }) { Text("إيقاف") }
                        OutlinedButton(onClick = { reason = ""; act = Pair(u, "delete") }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                    }
                }
                HorizontalDivider()
            }
        }
    }
    act?.let { (u, a) ->
        AlertDialog(
            onDismissRequest = { act = null },
            title = { Text(when (a) { "ban" -> "إيقاف " + u.optString("handle"); "unban" -> "رفع الإيقاف عن " + u.optString("handle"); else -> "حذف " + u.optString("handle") + " نهائياً؟" }) },
            text = {
                Column {
                    if (a == "delete") Text("تُحذف رسائله وكل بياناته ولا يمكن التراجع.", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                    if (a == "ban") OutlinedTextField(value = reason, onValueChange = { reason = it.take(200) }, label = { Text("السبب (يراه المستخدم)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(onClick = { vm.adminUserAct(u.optString("handle"), a, reason.trim(), q); act = null }) { Text("تأكيد") } },
            dismissButton = { TextButton(onClick = { act = null }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun AdminBroadcastTab(vm: MailVm) {
    var subject by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("يصل الإعلان إلى صندوق الوارد لدى كل المستخدمين باسم Rimail Team. الحد 3 إعلانات في اليوم.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(value = subject, onValueChange = { subject = it.take(150) }, label = { Text("العنوان") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = text, onValueChange = { text = it.take(5000) }, label = { Text("النص") }, minLines = 5, modifier = Modifier.fillMaxWidth())
        Button(onClick = { confirm = true }, enabled = subject.isNotBlank() && text.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("إرسال للجميع") }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("إرسال الإعلان للجميع؟") },
        text = { Text("لا يمكن سحبه بعد الإرسال.") },
        confirmButton = { TextButton(onClick = { confirm = false; vm.adminBroadcast(subject.trim(), text.trim()) { subject = ""; text = "" } }) { Text("إرسال") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("إلغاء") } }
    )
}
