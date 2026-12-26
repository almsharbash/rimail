package com.rimail.calendar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime

// ====================== تسجيل الدخول ======================
@Composable
fun LoginScreen(vm: CalVm) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().padding(28.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text("تقويم Rimail", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Text("مواعيدك وتذكيراتك على كل أجهزتك", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(28.dp))
        OutlinedTextField(user, { user = it }, Modifier.fillMaxWidth(), label = { Text("اسم المستخدم في Rimail") }, singleLine = true,
            suffix = { Text("@rimail.app") })
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(pass, { pass = it }, Modifier.fillMaxWidth(), label = { Text("كلمة المرور") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        Spacer(Modifier.height(18.dp))
        Button(onClick = { vm.login(user, pass) }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            if (vm.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text("دخول")
        }
        Spacer(Modifier.height(16.dp))
        Text("ليس لديك حساب؟ أنشئه من تطبيق Rimail ثم ارجع هنا.", fontSize = 13.sp, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ====================== الشاشة الرئيسية ======================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(vm: CalVm) {
    var menu by remember { mutableStateOf(false) }
    var confirmOut by remember { mutableStateOf(false) }
    val m = vm.month
    val first = m.atDay(1)
    val offset = ((first.dayOfWeek.value - vm.weekStart.value) + 7) % 7
    val rows = (offset + m.lengthOfMonth() + 6) / 7
    val gridStart = first.minusDays(offset.toLong())
    val gridEnd = gridStart.plusDays(rows * 7L)
    val marks = remember(vm.events, m, vm.weekStart) { vm.marks(gridStart, gridEnd) }
    val day = remember(vm.events, vm.selected) { vm.dayEvents(vm.selected) }
    val today = LocalDate.now()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("تقويم Rimail") },
                actions = {
                    IconButton(onClick = { vm.month = YearMonth.now(); vm.selected = today }) { Icon(Icons.Filled.Today, "اليوم") }
                    IconButton(onClick = { vm.sync() }) {
                        if (vm.syncing) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.Filled.Sync, "مزامنة")
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "المزيد") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("بداية الأسبوع: " + dayName(vm.weekStart)) }, onClick = { menu = false; vm.cycleWeekStart() })
                            DropdownMenuItem(text = { Text("الحساب: " + vm.handle) }, onClick = { menu = false })
                            DropdownMenuItem(text = { Text("تسجيل الخروج") }, onClick = { menu = false; confirmOut = true })
                        }
                    }
                }
            )
        },
        floatingActionButton = { FloatingActionButton(onClick = { vm.newEvent(vm.selected) }) { Icon(Icons.Filled.Add, "موعد جديد") } }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // عنوان الشهر مع التنقل
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.month = m.minusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "الشهر السابق") }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(MONTHS[m.monthValue - 1] + " " + m.year, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    val h1 = hijri(first); val h2 = hijri(m.atEndOfMonth())
                    val hm1 = HIJRI_MONTHS[h1.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1]
                    val hm2 = HIJRI_MONTHS[h2.get(java.time.temporal.ChronoField.MONTH_OF_YEAR) - 1]
                    Text(if (hm1 == hm2) "$hm1 ${h1.get(java.time.temporal.ChronoField.YEAR)} هـ" else "$hm1 – $hm2 ${h2.get(java.time.temporal.ChronoField.YEAR)} هـ",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { vm.month = m.plusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "الشهر التالي") }
            }
            // أسماء الأيام
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                for (i in 0..6) Text(dayName(vm.weekStart.plus(i.toLong())), Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Clip)
            }
            // الشبكة
            Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                for (r in 0 until rows) Row(Modifier.fillMaxWidth()) {
                    for (c in 0..6) {
                        val d = gridStart.plusDays((r * 7 + c).toLong())
                        DayCell(Modifier.weight(1f), d, d.month == m.month, d == vm.selected, d == today, marks[d].orEmpty()) {
                            vm.selected = d
                            if (d.month != m.month) vm.month = YearMonth.from(d)
                        }
                    }
                }
            }
            HorizontalDivider()
            // اليوم المحدد
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(fmtDate(vm.selected), fontWeight = FontWeight.Bold)
                Text(hijriFull(vm.selected) + " هـ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                if (day.isEmpty()) item { Text("لا مواعيد في هذا اليوم. اضغط + لإضافة موعد.", Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                items(day, key = { it.first.cid + it.second }) { (e, occ) ->
                    Row(Modifier.fillMaxWidth().clickable { vm.edit(e) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(EV_COLORS[e.color.coerceIn(0, 11)]))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(fmtRange(e, occ) + (if (e.place.isNotBlank()) " — " + e.place else ""), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (e.rep != "none") Text("↻", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (e.dirty) Text(" ●", fontSize = 8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
    if (confirmOut) AlertDialog(
        onDismissRequest = { confirmOut = false },
        title = { Text("تسجيل الخروج؟") },
        text = { Text("تبقى مواعيدك محفوظة في حسابك وتعود عند الدخول مجدداً.") },
        confirmButton = { TextButton(onClick = { confirmOut = false; vm.logout() }) { Text("خروج") } },
        dismissButton = { TextButton(onClick = { confirmOut = false }) { Text("إلغاء") } }
    )
}

@Composable
private fun DayCell(mod: Modifier, d: LocalDate, inMonth: Boolean, selected: Boolean, today: Boolean, marks: List<Int>, onClick: () -> Unit) {
    val dim = if (inMonth) 1f else 0.35f
    Column(mod.height(54.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .then(if (today && !selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            Text(d.dayOfMonth.toString(), fontSize = 14.sp, fontWeight = if (today || selected) FontWeight.Bold else FontWeight.Normal,
                color = (if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface).copy(alpha = dim))
        }
        Text(hijriDay(d).toString(), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = dim))
        Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            marks.distinct().take(3).forEach { Box(Modifier.size(5.dp).clip(CircleShape).background(EV_COLORS[it.coerceIn(0, 11)].copy(alpha = dim))) }
        }
    }
}

// ====================== محرر الموعد ======================
private val REM_OPTIONS = listOf(0, 10, 30, 60, 1440)
private val REPEATS = listOf("none" to "بدون", "daily" to "يومياً", "weekly" to "أسبوعياً", "monthly" to "شهرياً", "yearly" to "سنوياً")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(vm: CalVm) {
    val ev = vm.editing ?: return
    val ctx = LocalContext.current
    var title by remember(ev.cid) { mutableStateOf(ev.title) }
    var place by remember(ev.cid) { mutableStateOf(ev.place) }
    var notes by remember(ev.cid) { mutableStateOf(ev.notes) }
    var allDay by remember(ev.cid) { mutableStateOf(ev.allDay) }
    var color by remember(ev.cid) { mutableStateOf(ev.color) }
    var rems by remember(ev.cid) { mutableStateOf(ev.rem.toSet()) }
    var rep by remember(ev.cid) { mutableStateOf(ev.rep) }
    var repUntil by remember(ev.cid) { mutableStateOf(if (ev.repUntil > 0) ev.repUntil.toDate() else null as LocalDate?) }
    var sDate by remember(ev.cid) { mutableStateOf(ev.start.toDate()) }
    var sTime by remember(ev.cid) { mutableStateOf(ZonedDateTime.ofInstant(java.time.Instant.ofEpochSecond(ev.start), ZONE).toLocalTime().withSecond(0).withNano(0)) }
    var eDate by remember(ev.cid) { mutableStateOf(if (ev.allDay) (ev.end - 1).toDate() else ev.end.toDate()) }
    var eTime by remember(ev.cid) { mutableStateOf(ZonedDateTime.ofInstant(java.time.Instant.ofEpochSecond(ev.end), ZONE).toLocalTime().withSecond(0).withNano(0)) }
    var confirmDel by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    fun pickDate(cur: LocalDate, on: (LocalDate) -> Unit) {
        DatePickerDialog(ctx, { _, y, mo, d -> on(LocalDate.of(y, mo + 1, d)) }, cur.year, cur.monthValue - 1, cur.dayOfMonth).show()
    }
    fun pickTime(cur: LocalTime, on: (LocalTime) -> Unit) {
        TimePickerDialog(ctx, { _, h, mi -> on(LocalTime.of(h, mi)) }, cur.hour, cur.minute, false).show()
    }
    fun startSecs(): Long = if (allDay) sDate.startSec() else sDate.atTime(sTime).atZone(ZONE).toEpochSecond()
    fun endSecs(): Long = if (allDay) eDate.plusDays(1).startSec() else eDate.atTime(eTime).atZone(ZONE).toEpochSecond()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (vm.editingNew) "موعد جديد" else "تعديل الموعد") },
                navigationIcon = { IconButton(onClick = { vm.editing = null }) { Icon(Icons.Filled.Close, "إغلاق") } },
                actions = {
                    if (!vm.editingNew) IconButton(onClick = { confirmDel = true }) { Icon(Icons.Filled.Delete, "حذف") }
                    TextButton(onClick = {
                        val s = startSecs(); val e = endSecs()
                        when {
                            title.isBlank() -> err = "اكتب عنوان الموعد"
                            e < s -> err = "وقت النهاية قبل وقت البداية"
                            else -> vm.save(ev.copy(title = title.trim(), place = place.trim(), notes = notes.trim(), start = s, end = e, allDay = allDay, color = color,
                                rem = rems.sorted(), rep = rep, repUntil = if (rep == "none") 0L else (repUntil?.plusDays(1)?.startSec()?.minus(1) ?: 0L)))
                        }
                    }) { Text("حفظ", fontWeight = FontWeight.Bold) }
                }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(title, { title = it.take(200) }, Modifier.fillMaxWidth(), label = { Text("العنوان") }, singleLine = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("طوال اليوم", Modifier.weight(1f)); Switch(allDay, { allDay = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("من", Modifier.width(36.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { pickDate(sDate) { sDate = it; if (eDate.isBefore(it)) eDate = it } }) { Text(fmtDate(sDate), fontSize = 13.sp) }
                if (!allDay) { Spacer(Modifier.width(8.dp)); OutlinedButton(onClick = { pickTime(sTime) { sTime = it; if (eDate == sDate && eTime.isBefore(it)) eTime = it.plusHours(1) } }) { Text(fmtClock(sDate.atTime(sTime).atZone(ZONE).toEpochSecond()), fontSize = 13.sp) } }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("إلى", Modifier.width(36.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { pickDate(eDate) { eDate = it } }) { Text(fmtDate(eDate), fontSize = 13.sp) }
                if (!allDay) { Spacer(Modifier.width(8.dp)); OutlinedButton(onClick = { pickTime(eTime) { eTime = it } }) { Text(fmtClock(eDate.atTime(eTime).atZone(ZONE).toEpochSecond()), fontSize = 13.sp) } }
            }
            OutlinedTextField(place, { place = it.take(200) }, Modifier.fillMaxWidth(), label = { Text("المكان (اختياري)") }, singleLine = true)
            OutlinedTextField(notes, { notes = it.take(2000) }, Modifier.fillMaxWidth(), label = { Text("ملاحظات (اختياري)") }, minLines = 2)

            Text("اللون", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EV_COLORS.forEachIndexed { i, c ->
                    Box(Modifier.size(34.dp).clip(CircleShape).background(c).clickable { color = i }
                        .then(if (color == i) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier))
                }
            }

            Text("التذكير", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                REM_OPTIONS.forEach { m ->
                    FilterChip(selected = m in rems, onClick = { rems = if (m in rems) rems - m else rems + m }, label = { Text(remLabel(m)) })
                }
            }
            if (allDay) Text("تذكير الموعد طوال اليوم يصل الساعة 9 صباحاً من ذلك اليوم.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Text("التكرار", fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                REPEATS.forEach { (k, label) -> FilterChip(selected = rep == k, onClick = { rep = k }, label = { Text(label) }) }
            }
            if (rep != "none") Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ينتهي:", Modifier.padding(end = 8.dp))
                OutlinedButton(onClick = { pickDate(repUntil ?: sDate.plusMonths(1)) { repUntil = it } }) { Text(repUntil?.let { fmtDate(it) } ?: "بلا نهاية — اضغط لتحديد تاريخ", fontSize = 13.sp) }
                if (repUntil != null) TextButton(onClick = { repUntil = null }) { Text("إلغاء") }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
    err?.let { m -> AlertDialog(onDismissRequest = { err = null }, text = { Text(m) }, confirmButton = { TextButton(onClick = { err = null }) { Text("حسناً") } }) }
    if (confirmDel) AlertDialog(
        onDismissRequest = { confirmDel = false },
        title = { Text("حذف الموعد؟") },
        text = { Text(if (ev.rep != "none") "سيُحذف الموعد وكل تكراراته." else "لا يمكن التراجع عن الحذف.") },
        confirmButton = { TextButton(onClick = { confirmDel = false; vm.delete(ev.cid) }) { Text("حذف", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDel = false }) { Text("إلغاء") } }
    )
}
